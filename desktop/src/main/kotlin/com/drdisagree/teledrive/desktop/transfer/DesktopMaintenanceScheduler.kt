package com.drdisagree.teledrive.desktop.transfer

import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.telegram.TelegramAuthState
import com.drdisagree.teledrive.core.transfer.MaintenanceScheduler
import com.drdisagree.teledrive.core.update.UpdateChecker
import com.drdisagree.teledrive.core.update.UpdateNotices
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.CacheRepository
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TelegramAuthRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class DesktopMaintenanceScheduler(
    private val backupRepository: BackupRepository,
    private val telegramAuthRepository: TelegramAuthRepository,
    private val settingsRepository: SettingsRepository,
    private val channelRepository: ChannelRepository,
    private val folderWatcher: DesktopFolderWatcher,
    private val updateChecker: UpdateChecker,
    private val updateNotices: UpdateNotices,
    private val cacheRepository: CacheRepository,
    private val trashRepository: TrashRepository,
    dispatchers: DispatcherProvider
) : MaintenanceScheduler {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val jobs = mutableListOf<Job>()
    private var updateJob: Job? = null
    private var scheduled: List<Any>? = null
    private var housekeepingJob: Job? = null

    @Synchronized
    override fun scheduleUpdateCheck(enabled: Boolean) {
        updateJob?.cancel()
        updateJob = null
        if (!enabled) return

        updateJob = scope.launch {
            while (isActive) {
                runCatching { checkForUpdate() }
                delay(UPDATE_POLL_MINUTES.minutes)
            }
        }
    }

    private suspend fun checkForUpdate() {
        val prefs = settingsRepository.preferences.first()
        if (!prefs.onboardingComplete || !prefs.updateCheckEnabled) return

        val elapsed = System.currentTimeMillis() - prefs.lastUpdateCheckAt
        if (elapsed < UPDATE_INTERVAL_HOURS.hours.inWholeMilliseconds) return

        val result = updateChecker.newerRelease()
        if (result.isFailure) return
        settingsRepository.update { it.copy(lastUpdateCheckAt = System.currentTimeMillis()) }

        val release = result.getOrNull() ?: return
        if (release.version == prefs.notifiedUpdateVersion) return
        if (release.version == prefs.skippedUpdateVersion) return

        settingsRepository.update { it.copy(notifiedUpdateVersion = release.version) }
        updateNotices.post(release)
    }

    @Synchronized
    override fun scheduleAll(
        backupEnabled: Boolean,
        backupIntervalHours: Int,
        wifiOnly: Boolean,
        chargingOnly: Boolean,
        instantBackup: Boolean,
        updateChecks: Boolean
    ) {
        if (updateChecks != (updateJob != null)) scheduleUpdateCheck(updateChecks)

        if (housekeepingJob == null) {
            housekeepingJob = scope.launch {
                while (isActive) {
                    delay(HOUSEKEEPING_DELAY_MINUTES.minutes)
                    runCatching { keepHouse() }
                    delay(HOUSEKEEPING_INTERVAL_HOURS.hours - HOUSEKEEPING_DELAY_MINUTES.minutes)
                }
            }
        }

        val params = listOf(backupEnabled, backupIntervalHours, instantBackup)
        if (params == scheduled) return
        scheduled = params

        jobs.forEach { it.cancel() }
        jobs.clear()
        if (!backupEnabled) return

        val interval = backupIntervalHours.coerceAtLeast(1).hours
        jobs += scope.launch {
            while (isActive) {
                delay(interval)
                backUp(BackupTrigger.SCHEDULED)
            }
        }

        if (instantBackup) {
            jobs += scope.launch {
                while (isActive) {
                    delay(SWEEP_INTERVAL_MINUTES.minutes)
                    backUp(BackupTrigger.AUTOMATIC)
                }
            }

            jobs += scope.launch {
                backupFolders()
                    .flatMapLatest { folderWatcher.changes(it) }
                    .debounce(INSTANT_DELAY_SECONDS.seconds)
                    .collect { backUp(BackupTrigger.AUTOMATIC) }
            }
        }
    }

    private suspend fun keepHouse() {
        val prefs = settingsRepository.preferences.first()
        cacheRepository.enforceLimit(prefs.maxCacheSizeMb.toLong() * 1024 * 1024)

        if (!prefs.onboardingComplete || prefs.trashAutoClearDays <= 0) return

        val ready = withTimeoutOrNull(AUTH_TIMEOUT_SECONDS.seconds) {
            telegramAuthRepository.authState.first { it == TelegramAuthState.Ready }
        } != null
        if (ready) trashRepository.clearExpired(prefs.trashAutoClearDays)
    }

    private fun backupFolders(): Flow<Set<String>> = channelRepository.observeChannels()
        .map { channels -> channels.flatMapTo(HashSet()) { it.backingUpFolders } }
        .distinctUntilChanged()

    private suspend fun backUp(trigger: BackupTrigger) {
        val prefs = settingsRepository.preferences.first()
        if (!prefs.onboardingComplete || !prefs.autoBackupEnabled) return

        val ready = withTimeoutOrNull(AUTH_TIMEOUT_SECONDS.seconds) {
            telegramAuthRepository.authState.first { it == TelegramAuthState.Ready }
        } != null
        if (!ready) return

        backupRepository.startBackup(trigger)
    }

    private companion object {
        const val SWEEP_INTERVAL_MINUTES = 60
        const val INSTANT_DELAY_SECONDS = 30
        const val AUTH_TIMEOUT_SECONDS = 45
        const val UPDATE_POLL_MINUTES = 60
        const val UPDATE_INTERVAL_HOURS = 24
        const val HOUSEKEEPING_DELAY_MINUTES = 5
        const val HOUSEKEEPING_INTERVAL_HOURS = 24
    }
}
