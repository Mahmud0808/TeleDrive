package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.core.power.PowerMonitor
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Transient failures retry with exponential backoff; rate limits wait the server-given delay. */
class TransferQueueDrainer(
    private val transferDao: TransferDao,
    private val fileDao: FileDao,
    private val transferExecutor: TransferExecutor,
    private val backupSessionTracker: BackupSessionTracker,
    private val settingsRepository: SettingsRepository,
    private val networkMonitor: NetworkMonitor,
    private val powerMonitor: PowerMonitor,
    private val backupResumeScheduler: BackupResumeScheduler,
    private val damagedUploadNotifier: DamagedUploadNotifier,
    private val missingSourceCleaner: MissingSourceCleaner,
    private val rateLimitWaits: RateLimitWaits
) {

    private val claimLock = Mutex()
    private val executing = mutableMapOf<String, TransferType>()

    suspend fun drain(
        isStopped: () -> Boolean,
        onTerminalFailure: suspend (TransferEntity) -> Unit
    ): TransferDrainResult {
        var interrupted = false
        var backupsHeld = false

        try {
            coroutineScope {
                List(MAX_CONCURRENCY) { slot ->
                    launch {
                        while (true) {
                            if (isStopped()) {
                                interrupted = true
                                return@launch
                            }

                            val prefs = settingsRepository.preferences.first()
                            if (slot >= concurrencyOf(prefs)) {
                                if (!awaitSlot(slot)) return@launch
                                continue
                            }

                            val status = networkMonitor.currentStatus()
                            val blocked = status == NetworkStatus.UNAVAILABLE ||
                                    (status == NetworkStatus.METERED &&
                                            !prefs.allowMeteredTransfers)
                            if (blocked) {
                                interrupted = true
                                return@launch
                            }

                            val hold = BackupGate.hold(prefs, status, powerMonitor.isCharging())
                            val next = claimNextQueued(includeBackups = hold == null)
                            if (next == null) {
                                if (hold != null && transferDao.hasQueued(TransferType.BACKUP)) {
                                    backupsHeld = true
                                }
                                if (othersBusy()) {
                                    delay(IDLE_POLL_MS.milliseconds)
                                    continue
                                }
                                return@launch
                            }

                            try {
                                runTransfer(next, prefs.transferRetryCount, onTerminalFailure)
                            } catch (e: CancellationException) {
                                withContext(NonCancellable) { transferDao.requeueIfRunning(next) }
                                throw e
                            } finally {
                                withContext(NonCancellable) {
                                    claimLock.withLock { executing.remove(next) }
                                }
                            }
                        }
                    }
                }.joinAll()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            SafeLog.w(TAG, "Draining the transfer queue failed", e)
            interrupted = true
        }

        if (backupsHeld) scheduleResume()
        if (interrupted) {
            withContext(NonCancellable) {
                claimLock.withLock { executing.clear() }
                transferDao.requeueRunning()
            }
            return TransferDrainResult.INTERRUPTED
        }
        return TransferDrainResult.COMPLETED
    }

    suspend fun hasRunnableWork(): Boolean {
        val prefs = settingsRepository.preferences.first()
        val hold = currentHold(prefs)
        if (nextClaimable(includeBackups = hold == null) != null) return true
        if (hold != null && transferDao.hasQueued(TransferType.BACKUP)) scheduleResume()
        return false
    }

    private fun currentHold(prefs: UserPreferences) =
        BackupGate.hold(prefs, networkMonitor.currentStatus(), powerMonitor.isCharging())

    private suspend fun scheduleResume() {
        val prefs = settingsRepository.preferences.first()
        backupResumeScheduler.resumeWhen(prefs.backupChargingOnly, prefs.backupWifiOnly)
    }

    private fun concurrencyOf(prefs: UserPreferences): Int =
        prefs.transferConcurrency.coerceIn(1, MAX_CONCURRENCY)

    /**
     * Raising the setting wakes a parked slot at once; returns false once the queue drains so the
     * slot can finish.
     */
    private suspend fun awaitSlot(slot: Int): Boolean {
        val widened = withTimeoutOrNull(SLOT_WAIT_MS.milliseconds) {
            settingsRepository.preferences.first { slot < concurrencyOf(it) }
        }
        if (widened != null) return true

        val hold = currentHold(settingsRepository.preferences.first())
        return nextClaimable(includeBackups = hold == null) != null
    }

    private suspend fun nextClaimable(
        includeBackups: Boolean,
        skip: Set<String> = emptySet(),
        includeUploads: Boolean = true
    ): TransferEntity? {
        val types = TransferType.entries.filter { type ->
            (includeBackups || type != TransferType.BACKUP) &&
                    (includeUploads || type.isIncoming)
        }
        if (types.isEmpty()) return null
        return transferDao.nextQueuedOf(types, skip.size + 1).firstOrNull { it.id !in skip }
    }

    private suspend fun claimNextQueued(includeBackups: Boolean): String? = claimLock.withLock {
        val uploading = executing.values.any { !it.isIncoming }
        var next: TransferEntity
        do {
            next = nextClaimable(includeBackups, executing.keys, includeUploads = !uploading)
                ?: return@withLock null
        } while (transferDao.claimQueued(next.id, System.currentTimeMillis()) == 0)

        executing[next.id] = next.type
        next.id
    }

    private suspend fun othersBusy(): Boolean = claimLock.withLock { executing.isNotEmpty() }

    private suspend fun runTransfer(
        transferId: String,
        maxRetries: Int,
        onTerminalFailure: suspend (TransferEntity) -> Unit
    ) {
        var attempt = 0
        var rateLimitAttempt = 0
        var lastProgressBeforeRateLimit = -1L
        while (true) {
            val current = transferDao.byId(transferId) ?: return
            if (current.state != TransferState.RUNNING) return

            when (val outcome = transferExecutor.execute(current)) {
                is TransferOutcome.Completed -> {
                    refreshSession(current.backupSessionId)
                    return
                }

                is TransferOutcome.Paused -> {
                    if (transferDao.byId(transferId)?.state == TransferState.RUNNING) {
                        markState(transferId, TransferState.PAUSED)
                    }
                    return
                }

                is TransferOutcome.Canceled -> {
                    markState(transferId, TransferState.CANCELLED)
                    refreshSession(current.backupSessionId)
                    return
                }

                is TransferOutcome.SourceGone -> {
                    current.fileId?.let { fileId ->
                        withContext(NonCancellable) { missingSourceCleaner.purge(listOf(fileId)) }
                    }
                    return
                }

                is TransferOutcome.RateLimited -> {
                    val currentProgress = transferDao.byId(transferId)?.transferredBytes
                        ?: current.transferredBytes
                    if (currentProgress > lastProgressBeforeRateLimit) {
                        rateLimitAttempt = 0
                    }
                    lastProgressBeforeRateLimit = currentProgress
                    rateLimitAttempt++

                    val serverWait = outcome.retryAfterSeconds + 1
                    val waitSeconds = if (outcome.retryAfterSeconds <= 0 || rateLimitAttempt <= 1) {
                        serverWait
                    } else {
                        val escalated = (BASE_BACKOFF_SECONDS shl (rateLimitAttempt - 1).coerceAtMost(8))
                            .coerceAtMost(MAX_BACKOFF_SECONDS)
                        maxOf(serverWait, escalated)
                    }

                    SafeLog.w(
                        TAG,
                        "${current.type} rate limited (#$rateLimitAttempt), waiting ${waitSeconds}s"
                    )

                    rateLimitWaits.during(transferId, waitSeconds) {
                        awaitRetry(transferId, waitSeconds)
                    }
                }

                is TransferOutcome.Failed -> {
                    attempt++
                    SafeLog.w(
                        TAG,
                        "${current.type} attempt $attempt failed: ${loggableReason(outcome.message)}"
                    )

                    if (attempt > maxRetries) {
                        failTransfer(current, outcome, onTerminalFailure)
                        return
                    }

                    val backoffSeconds =
                        (BASE_BACKOFF_SECONDS shl (attempt - 1)).coerceAtMost(MAX_BACKOFF_SECONDS)
                    awaitRetry(transferId, backoffSeconds)
                }
            }
        }
    }

    private suspend fun failTransfer(
        transfer: TransferEntity,
        outcome: TransferOutcome.Failed,
        onTerminalFailure: suspend (TransferEntity) -> Unit
    ) {
        withContext(NonCancellable) {
            transferDao.setFailed(
                transfer.id,
                TransferState.FAILED,
                outcome.message,
                System.currentTimeMillis()
            )

            transfer.fileId?.let { fileId ->
                fileDao.setBackupStateIfLocalOnly(fileId, BackupState.FAILED)
            }

            if (outcome.damaged) {
                damagedUploadNotifier.report(transfer.displayName, transfer.chatId)
            } else {
                onTerminalFailure(transfer)
            }
        }

        refreshSession(transfer.backupSessionId)
    }

    private suspend fun awaitRetry(transferId: String, seconds: Int) {
        withTimeoutOrNull(seconds.seconds) {
            transferDao.observeById(transferId).first { it?.state != TransferState.RUNNING }
        }
    }

    private suspend fun refreshSession(sessionId: String?) {
        withContext(NonCancellable) { backupSessionTracker.refresh(sessionId) }
    }

    private suspend fun markState(transferId: String, state: TransferState) {
        withContext(NonCancellable) {
            transferDao.setState(transferId, state, System.currentTimeMillis())
        }
    }

    private companion object {
        const val TAG = "TransferQueue"
        const val MAX_CONCURRENCY = 6
        const val SLOT_WAIT_MS = 5_000L
        const val IDLE_POLL_MS = 1_000L
        const val BASE_BACKOFF_SECONDS = 2
        const val MAX_BACKOFF_SECONDS = 300
    }
}
