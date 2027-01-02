package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramLimits
import com.drdisagree.teledrive.core.transfer.BackupSessionTracker
import com.drdisagree.teledrive.core.transfer.FileParts
import com.drdisagree.teledrive.core.transfer.MissingSourceCleaner
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.mapper.toDomain
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.PendingUploads
import com.drdisagree.teledrive.domain.model.TransferProgress
import com.drdisagree.teledrive.domain.model.TransferSection
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.usecase.ValidateUploadUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class TransferRepositoryImpl(
    private val transferDao: TransferDao,
    private val fileDao: FileDao,
    private val telegramClient: TelegramClient,
    private val transferScheduler: TransferScheduler,
    private val settingsRepository: SettingsRepository,
    private val validateUpload: ValidateUploadUseCase,
    private val storageInspector: StorageInspector,
    private val backupSessionTracker: BackupSessionTracker,
    private val driveKeys: DriveKeys,
    private val missingSourceCleaner: MissingSourceCleaner
) : TransferRepository {

    private val enqueueLock = Mutex()

    override fun observeSection(
        section: TransferSection,
        limit: Int,
        chatId: Long?
    ): Flow<List<TransferTask>> = when (section) {
        TransferSection.ACTIVE -> transferDao.observeActive(limit, chatId)
        TransferSection.PAUSED -> transferDao.observePaused(limit, chatId)
        TransferSection.FAILED -> transferDao.observeFailed(limit, chatId)
        TransferSection.COMPLETED -> transferDao.observeCompleted(limit, chatId)
    }.map { list -> list.map { it.toDomain() } }

    override fun observeSectionCount(section: TransferSection, chatId: Long?): Flow<Int> =
        when (section) {
            TransferSection.ACTIVE -> transferDao.observeActiveCount(chatId)
            TransferSection.PAUSED -> transferDao.observeCountByState(TransferState.PAUSED, chatId)
            TransferSection.FAILED -> transferDao.observeCountByState(TransferState.FAILED, chatId)
            TransferSection.COMPLETED ->
                transferDao.observeCountByState(TransferState.COMPLETED, chatId)
        }

    override fun observeActiveCount(chatId: Long?): Flow<Int> =
        transferDao.observeActiveCount(chatId)

    override fun observeActiveProgress(chatId: Long?): Flow<TransferProgress> =
        transferDao.observeActiveTotals(chatId)
            .map { TransferProgress(it.count, it.totalBytes, it.doneBytes) }
            .distinctUntilChanged()

    override fun observeActiveForFile(fileId: String): Flow<TransferTask?> =
        transferDao.observeActiveForFile(fileId).map { it?.toDomain() }

    override fun observeActiveDownloads(): Flow<List<TransferTask>> =
        transferDao.observeActiveDownloads().map { list -> list.map { it.toDomain() } }

    override suspend fun enqueueUpload(fileId: String, priority: Int): AppResult<String> =
        enqueue(fileId, TransferType.UPLOAD, priority)

    /**
     * Orphans whose bytes exist are queued again; ones with nothing on disk or in Telegram are
     * dropped.
     */
    override suspend fun enqueuePendingUploads(): AppResult<PendingUploads> {
        val chatId = settingsRepository.preferences.first().storageChatId
        var removed = missingSourceCleaner.sweepDrive(chatId)

        val pending = fileDao.localOnlyFileIds(chatId)
        val orphaned = fileDao.queuedWithoutTransferFileIds(chatId)
        val requeue = mutableListOf<String>()

        if (orphaned.isNotEmpty()) {
            val phantoms = mutableListOf<String>()
            orphaned.chunked(SQL_BATCH).flatMap { fileDao.byIds(it) }.forEach { entity ->
                val exists = entity.localPath?.let { File(it).exists() } == true
                when {
                    exists -> requeue.add(entity.id)
                    entity.remoteFileId == null -> phantoms.add(entity.id)
                    else -> fileDao.setBackupState(entity.id, BackupState.NONE)
                }
            }

            requeue.chunked(SQL_BATCH).forEach { fileDao.setBackupStates(it, BackupState.NONE) }

            if (phantoms.isNotEmpty()) {
                SafeLog.w(TAG, "Dropping ${phantoms.size} queued records with no bytes left")
                phantoms.chunked(SQL_BATCH).forEach { fileDao.deleteByIds(it) }
                removed += phantoms.size
            }
        }

        val empty = mutableListOf<String>()
        var unavailable = 0
        val uploadable = (pending + requeue).chunked(SQL_BATCH).flatMap { chunk ->
            fileDao.byIds(chunk).mapNotNull { entity ->
                val source = entity.localPath?.let(::File) ?: return@mapNotNull null
                val size = source.length()

                when {
                    source.isFile && size > 0 -> {
                        if (entity.sizeBytes != size) fileDao.setSize(entity.id, size)
                        entity.id
                    }

                    source.isFile -> {
                        if (entity.remoteFileId == null) empty.add(entity.id)
                        null
                    }

                    entity.remoteFileId == null -> {
                        unavailable++
                        null
                    }

                    else -> entity.id
                }
            }
        }

        if (empty.isNotEmpty()) {
            SafeLog.w(TAG, "Removing ${empty.size} empty files that cannot be uploaded")
            missingSourceCleaner.purge(empty)
            removed += empty.size
        }

        var rejection: AppError? = null
        val queued = enqueueBatch(uploadable, TransferType.UPLOAD, sessionId = null) {
            if (rejection == null) rejection = it
        }

        return AppResult.Success(PendingUploads(queued, removed, unavailable, rejection))
    }

    override suspend fun unavailablePendingCount(chatId: Long?): Int = withContext(Dispatchers.IO) {
        fileDao.localOnlyFileIds(chatId).chunked(SQL_BATCH).sumOf { chunk ->
            fileDao.byIds(chunk).count { entity ->
                entity.remoteFileId == null && entity.localPath?.let { File(it).isFile } == false
            }
        }
    }

    override suspend fun removeMissingFiles(chatId: Long?): Int = withContext(Dispatchers.IO) {
        missingSourceCleaner.sweepDrive(chatId)
    }

    override suspend fun enqueueDownload(fileId: String, priority: Int): AppResult<String> =
        enqueueIncoming(fileId, TransferType.DOWNLOAD, priority)

    override suspend fun enqueueReplacement(fileId: String): AppResult<String> =
        enqueueIncoming(fileId, TransferType.REPLACE)

    private suspend fun enqueueIncoming(
        fileId: String,
        type: TransferType,
        priority: Int = 0
    ): AppResult<String> {
        val entity = fileDao.byId(fileId) ?: return AppResult.Failure(AppError.NotFound)
        val rejection = downloadRejection(entity)

        return if (rejection != null) AppResult.Failure(rejection) else enqueueLock.withLock {
            transferDao.unfinishedIdsForFiles(listOf(fileId)).firstOrNull()
                ?.let { AppResult.Success(it) }
                ?: insertTransfer(
                    entity.id,
                    entity.name,
                    entity.sizeBytes,
                    entity.chatId,
                    type,
                    priority,
                    null
                )
        }
    }

    private fun downloadRejection(entity: FileEntity): AppError? {
        val available = storageInspector.availableBytes()
        val required = entity.sizeBytes + STORAGE_MARGIN

        return when {
            entity.remoteFileId == null -> AppError.NoRemoteCopy
            available < required -> AppError.InsufficientStorage(required, available)
            else -> null
        }
    }

    suspend fun enqueueBackup(
        fileId: String,
        sessionId: String,
        priority: Int = 0
    ): AppResult<String> = enqueue(fileId, TransferType.BACKUP, priority, sessionId)

    override suspend fun enqueueBackupBatch(
        fileIds: List<String>,
        sessionId: String
    ): AppResult<Int> = AppResult.Success(
        enqueueBatch(fileIds, TransferType.BACKUP, sessionId)
    )

    private suspend fun enqueueBatch(
        fileIds: List<String>,
        type: TransferType,
        sessionId: String?,
        rejected: (AppError) -> Unit = {}
    ): Int {
        if (fileIds.isEmpty()) return 0

        val limits = currentLimits()
        val prefs = settingsRepository.preferences.first()
        val availableBytes = storageInspector.availableBytes()
        var queued = 0
        var waiting = 0

        for (chunk in fileIds.chunked(SQL_BATCH)) enqueueLock.withLock {
            val alreadyQueued = transferDao.unfinishedFileIds(chunk).toSet()
            waiting += alreadyQueued.size
            if (sessionId != null && alreadyQueued.isNotEmpty()) {
                transferDao.adoptIntoSession(alreadyQueued.toList(), sessionId)
            }

            val now = System.currentTimeMillis()
            val transfers = mutableListOf<TransferEntity>()

            for (fileId in chunk) {
                if (fileId in alreadyQueued) continue
                val entity = fileDao.byId(fileId) ?: continue
                if (entity.localPath == null) continue

                val scratch = if (driveKeys.encryptsUploads(entity.chatId ?: prefs.storageChatId)) {
                    minOf(entity.sizeBytes, FileParts.PART_SIZE)
                } else {
                    0
                }
                val rejection = validateUpload(
                    fileSizeBytes = entity.sizeBytes,
                    limits = limits,
                    availableLocalBytes = availableBytes,
                    requiredScratchBytes = scratch,
                    splitsIfTooLarge = true
                )

                if (rejection != null) {
                    rejected(rejection)
                    continue
                }

                fileDao.setBackupStateIfLocalOnly(entity.id, BackupState.QUEUED)
                transfers += TransferEntity(
                    id = UUID.randomUUID().toString(),
                    type = type,
                    fileId = entity.id,
                    displayName = entity.name,
                    localPath = null,
                    chatId = entity.chatId,
                    messageId = null,
                    remoteFileId = null,
                    sizeBytes = entity.sizeBytes,
                    state = TransferState.QUEUED,
                    priority = 0,
                    backupSessionId = sessionId,
                    createdAt = now,
                    updatedAt = now
                )
            }

            if (transfers.isNotEmpty()) {
                transferDao.upsertAll(transfers)
                queued += transfers.size
            }
        }

        if (queued > 0 || waiting > 0) kickWorker()
        return queued
    }

    private suspend fun enqueue(
        fileId: String,
        type: TransferType,
        priority: Int,
        sessionId: String? = null
    ): AppResult<String> {
        val entity = fileDao.byId(fileId) ?: return AppResult.Failure(AppError.NotFound)
        if (entity.localPath == null) {
            return AppResult.Failure(AppError.NoLocalCopy)
        }

        transferDao.unfinishedIdsForFiles(listOf(fileId)).firstOrNull()
            ?.let { return AppResult.Success(it) }

        val limits = currentLimits()
        val prefs = settingsRepository.preferences.first()
        val scratch = if (driveKeys.encryptsUploads(entity.chatId ?: prefs.storageChatId)) {
            minOf(entity.sizeBytes, FileParts.PART_SIZE)
        } else {
            0
        }

        validateUpload(
            fileSizeBytes = entity.sizeBytes,
            limits = limits,
            availableLocalBytes = storageInspector.availableBytes(),
            requiredScratchBytes = scratch,
            splitsIfTooLarge = true
        )?.let { return AppResult.Failure(it) }

        return enqueueLock.withLock {
            transferDao.unfinishedIdsForFiles(listOf(fileId)).firstOrNull()
                ?.let { return@withLock AppResult.Success(it) }

            fileDao.setBackupStateIfLocalOnly(entity.id, BackupState.QUEUED)
            insertTransfer(
                entity.id,
                entity.name,
                entity.sizeBytes,
                entity.chatId,
                type,
                priority,
                sessionId
            )
        }
    }

    private suspend fun insertTransfer(
        fileId: String,
        name: String,
        sizeBytes: Long,
        chatId: Long?,
        type: TransferType,
        priority: Int,
        sessionId: String?
    ): AppResult<String> {
        val now = System.currentTimeMillis()
        val transfer = TransferEntity(
            id = UUID.randomUUID().toString(),
            type = type,
            fileId = fileId,
            displayName = name,
            localPath = null,
            chatId = chatId,
            messageId = null,
            remoteFileId = null,
            sizeBytes = sizeBytes,
            state = TransferState.QUEUED,
            priority = priority,
            backupSessionId = sessionId,
            createdAt = now,
            updatedAt = now
        )

        transferDao.upsert(transfer)
        kickWorker()
        return AppResult.Success(transfer.id)
    }

    override suspend fun pause(id: String) {
        val transfer = transferDao.byId(id) ?: return
        if (transfer.state == TransferState.QUEUED || transfer.state == TransferState.RUNNING) {
            transferDao.setState(id, TransferState.PAUSED, System.currentTimeMillis())
            backupSessionTracker.refresh(transfer.backupSessionId)
        }
    }

    override suspend fun resume(id: String) {
        val transfer = transferDao.byId(id) ?: return
        if (transfer.state == TransferState.PAUSED || transfer.state == TransferState.FAILED) {
            transferDao.setState(id, TransferState.QUEUED, System.currentTimeMillis())
            backupSessionTracker.refresh(transfer.backupSessionId)
            kickWorker()
        }
    }

    override suspend fun cancel(id: String) {
        val transfer = transferDao.byId(id) ?: return
        if (transfer.state.isTerminal) {
            transferDao.deleteByIds(listOf(id))
        } else {
            transferDao.setState(id, TransferState.CANCELLED, System.currentTimeMillis())
            transfer.fileId?.let { fileDao.setBackupStateIfLocalOnly(it, BackupState.NONE) }
        }

        syncFileStates()
        backupSessionTracker.refresh(transfer.backupSessionId)
    }

    override suspend fun cancelForFiles(fileIds: List<String>) {
        if (fileIds.isEmpty()) return

        fileIds.chunked(SQL_BATCH)
            .flatMap { transferDao.unfinishedIdsForFiles(it) }
            .forEach { cancel(it) }
    }

    override suspend fun pauseAll(chatId: Long?) {
        transferDao.pauseAll(System.currentTimeMillis(), chatId)
        backupSessionTracker.refreshActive()
    }

    override suspend fun resumeAll(chatId: Long?) {
        transferDao.resumeAll(System.currentTimeMillis(), chatId)
        backupSessionTracker.refreshActive()
        kickWorker()
    }

    override suspend fun cancelAll(chatId: Long?) {
        transferDao.cancelAll(System.currentTimeMillis(), chatId)
        syncFileStates()
        backupSessionTracker.refreshActive()
    }

    override suspend fun retry(id: String) {
        val transfer = transferDao.byId(id) ?: return
        if (transfer.state == TransferState.FAILED || transfer.state == TransferState.CANCELLED) {
            transferDao.upsert(
                transfer.copy(
                    state = TransferState.QUEUED,
                    transferredBytes = 0,
                    errorMessage = null,
                    updatedAt = System.currentTimeMillis()
                )
            )

            kickWorker()
        }
    }

    override suspend fun retryFailed(chatId: Long?) {
        if (transferDao.retryFailed(System.currentTimeMillis(), chatId) > 0) kickWorker()
    }

    override suspend fun clearFinished(chatId: Long?) {
        transferDao.clearFinished(chatId)
        syncFileStates()
    }

    override suspend fun recoverOrphanedTransfers() {
        transferDao.requeueRunning()
        syncFileStates()
        kickWorker()
    }

    /** A backup state only means something while a transfer backs the file up. */
    private suspend fun syncFileStates() {
        fileDao.repairBackedUpStates()
        fileDao.clearStaleQueuedStates()
        fileDao.clearStaleFailedStates()
        fileDao.deleteCancelledBackupEntries()
        missingSourceCleaner.sweep()
        missingSourceCleaner.sweepParts()
    }

    override suspend fun discardLeftoverParts() = missingSourceCleaner.sweepParts()

    override suspend fun requeueRunningBackups() {
        transferDao.requeueRunningBackups()
    }

    override suspend fun cancelWaitingBackups(
        chatId: Long,
        matches: (path: String, sizeBytes: Long) -> Boolean
    ) {
        transferDao.waitingBackups(chatId)
            .filter { transfer ->
                val path = transfer.fileId?.let { fileDao.byId(it)?.localPath }
                path != null && matches(path, transfer.sizeBytes)
            }
            .forEach { cancel(it.id) }
    }

    private suspend fun kickWorker() {
        val prefs = settingsRepository.preferences.first()
        transferScheduler.kick(prefs.allowMeteredTransfers)
    }

    private suspend fun currentLimits(): TelegramLimits = try {
        telegramClient.getLimits()
    } catch (_: TelegramException) {
        TelegramLimits.REGULAR
    }

    companion object {
        private const val TAG = "TransferRepository"
        private const val STORAGE_MARGIN = 100L * 1024 * 1024
        private const val SQL_BATCH = 500
    }
}
