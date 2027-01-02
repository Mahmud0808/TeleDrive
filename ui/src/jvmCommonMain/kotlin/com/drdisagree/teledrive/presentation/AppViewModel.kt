package com.drdisagree.teledrive.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.security.AppLockManager
import com.drdisagree.teledrive.core.telegram.TelegramAuthState
import com.drdisagree.teledrive.core.transfer.DamagedUploads
import com.drdisagree.teledrive.core.update.AppUpdater
import com.drdisagree.teledrive.core.update.UpdateChecker
import com.drdisagree.teledrive.core.update.UpdateNotices
import com.drdisagree.teledrive.core.update.UpdateSession
import com.drdisagree.teledrive.data.repository.LocalDataWiper
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.LayoutDensity
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.domain.repository.TelegramAuthRepository
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.UserNotices
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import com.drdisagree.teledrive.presentation.platform.PowerSaveMonitor
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.message_drive_shared
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

class AppViewModel(
    private val settingsRepository: SettingsRepository,
    private val telegramAuthRepository: TelegramAuthRepository,
    private val syncRepository: SyncRepository,
    private val backupRepository: BackupRepository,
    private val channelRepository: ChannelRepository,
    private val appLockManager: AppLockManager,
    private val localDataWiper: LocalDataWiper,
    private val updateChecker: UpdateChecker,
    private val appUpdater: AppUpdater,
    private val damagedUploads: DamagedUploads,
    private val powerSaveMonitor: PowerSaveMonitor,
    private val updateNotices: UpdateNotices,
    private val notices: UserNotices
) : ViewModel() {

    val damagedUploadNames: StateFlow<List<String>> = damagedUploads.pending

    private val _sessionBroken = MutableStateFlow(false)
    val sessionBroken: StateFlow<Boolean> = _sessionBroken.asStateFlow()

    private val _sessionRevoked = MutableStateFlow(false)
    val sessionRevoked: StateFlow<Boolean> = _sessionRevoked.asStateFlow()

    private val _driveMissing = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val driveMissing = _driveMissing.asSharedFlow()

    val updateSession: StateFlow<UpdateSession?> = appUpdater.session

    private val _switchingDrive = MutableStateFlow(false)
    val switchingDrive: StateFlow<Boolean> = _switchingDrive.asStateFlow()

    @Volatile
    private var driveReady = false

    private var following: Job? = null
    private var watchingShares: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val glassPaused: Flow<Boolean> = settingsRepository.preferences
        .map { it.liquidGlass && it.liquidGlassBatterySaver }
        .distinctUntilChanged()
        .flatMapLatest { watch -> if (watch) powerSaveMonitor.powerSaving else flowOf(false) }

    val canEdit: StateFlow<Boolean> = channelRepository.observeChannels()
        .map { channels -> channels.firstOrNull { it.isActive }?.canEdit ?: true }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val uiState: StateFlow<AppUiState> = combine(
        settingsRepository.preferences,
        appLockManager.locked,
        appLockManager.hiddenLocked,
        glassPaused
    ) { prefs, locked, hiddenLocked, paused ->
        AppUiState(
            loading = false,
            onboardingComplete = prefs.onboardingComplete,
            theme = prefs.theme,
            language = prefs.language,
            themeColor = prefs.themeColor,
            themeStyle = prefs.themeStyle,
            pureBlack = prefs.pureBlack,
            liquidGlass = prefs.liquidGlass && !paused,
            compactLayout = prefs.layoutDensity == LayoutDensity.COMPACT,
            showFullNames = prefs.showFullNames,
            folderSizeBelowCount = prefs.folderSizeBelowCount,
            locked = locked,
            hiddenLocked = hiddenLocked
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch {
            appLockManager.onAppStarted()
            backupRepository.refreshActiveSessions()
            val started = telegramAuthRepository.startFromStoredCredentials()
            if (started is AppResult.Failure) _sessionBroken.value = true
        }

        channelRepository.lostDrives()
            .filter { driveReady }
            .onEach {
                if (channelRepository.activeDriveMissing()) {
                    _driveMissing.tryEmit(Unit)
                } else {
                    channelRepository.pruneDeleted()
                }
            }
            .launchIn(viewModelScope)

        checkForUpdate()

        updateNotices.found
            .onEach { release -> appUpdater.offer(release) }
            .launchIn(viewModelScope)

        telegramAuthRepository.sessionRevoked
            .onEach { if (uiState.value.onboardingComplete) _sessionRevoked.value = true }
            .launchIn(viewModelScope)

        combine(telegramAuthRepository.authState, uiState) { auth, ui ->
            !ui.loading && ui.onboardingComplete && auth == TelegramAuthState.WaitingForPhoneNumber
        }
            .filter { it }
            .onEach { _sessionRevoked.value = true }
            .launchIn(viewModelScope)

        combine(
            telegramAuthRepository.authState.map { it == TelegramAuthState.Ready },
            uiState.map { it.onboardingComplete }
        ) { ready, onboarded -> ready && onboarded }
            .distinctUntilChanged()
            .onEach { ready ->
                if (!ready) {
                    driveReady = false
                    watchingShares?.cancel()
                    stopFollowing()
                }
            }
            .filter { it }
            .onEach {
                channelRepository.refreshKnown()

                if (channelRepository.activeDriveMissing()) {
                    _driveMissing.tryEmit(Unit)
                    return@onEach
                }

                driveReady = true
                watchingShares?.cancel()
                watchingShares = channelRepository.newSharedDrives()
                    .onEach { notices.post(UiText.Resource(Res.string.message_drive_shared, it.displayName)) }
                    .launchIn(viewModelScope)

                syncRepository.syncOnStart()
                catchUpBackup()
                viewModelScope.launch { syncRepository.catchUpWithRemote() }
                startFollowing()
            }
            .launchIn(viewModelScope)
    }

    /** Folders live with each drive, so the check has to ask every channel. */
    private suspend fun catchUpBackup() {
        val channels = channelRepository.observeChannels().first()
        if (channels.all { it.backingUpFolders.isEmpty() }) return
        backupRepository.startBackup(BackupTrigger.SCHEDULED)
    }

    fun onAppStopped() {
        appLockManager.onAppStopped()
        stopFollowing()
    }

    fun onAppStarted() {
        viewModelScope.launch { appLockManager.onAppStarted() }
        if (driveReady) {
            viewModelScope.launch { syncRepository.catchUpWithRemote() }
            startFollowing()
        }
    }

    private fun startFollowing() {
        if (following?.isActive == true) return
        following = viewModelScope.launch { syncRepository.followRemoteChanges() }
    }

    private fun stopFollowing() {
        following?.cancel()
        following = null
    }

    /**
     * Runs at most once a day whatever the notification setting says;
     * [force] is for the notification tap, which asks for the answer now.
     */
    fun checkForUpdate(force: Boolean = false) {
        viewModelScope.launch {
            val prefs = settingsRepository.preferences.first()
            if (!prefs.onboardingComplete) return@launch
            val elapsed = System.currentTimeMillis() - prefs.lastUpdateCheckAt
            if (!force && elapsed < UPDATE_CHECK_INTERVAL_MS) return@launch

            val release = updateChecker.newerRelease().getOrElse { return@launch }
            settingsRepository.update { it.copy(lastUpdateCheckAt = System.currentTimeMillis()) }
            if (release == null) {
                appUpdater.cleanupAll()
                return@launch
            }
            if (!force && release.version == prefs.skippedUpdateVersion) return@launch
            appUpdater.offer(release)
        }
    }

    fun resetSession() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                telegramAuthRepository.logout()
                localDataWiper.wipe()
                settingsRepository.clearTelegramCredentials()
                settingsRepository.update {
                    it.copy(
                        onboardingComplete = false,
                        storageChatId = null,
                        backupFolders = emptySet()
                    )
                }
            }

            _sessionBroken.value = false
            _sessionRevoked.value = false
        }
    }

    suspend fun openDrive(chatId: Long): Boolean {
        val target = channelRepository.observeChannels().first().firstOrNull { it.chatId == chatId }
        if (target == null || target.isActive) return false

        val indicator = viewModelScope.launch {
            delay(SWITCH_INDICATOR_DELAY_MS.milliseconds)
            _switchingDrive.value = true
        }

        return try {
            viewModelScope.launch { channelRepository.switchTo(chatId) }

            withTimeoutOrNull(SWITCH_TIMEOUT_MS.milliseconds) {
                settingsRepository.preferences.first { it.storageChatId == chatId }
            } != null
        } finally {
            indicator.cancel()
            _switchingDrive.value = false
        }
    }

    fun dismissUpdate() = appUpdater.hideDialog()

    fun dismissDamagedUploads() = damagedUploads.dismiss()

    fun unlock() = appLockManager.unlock()

    private companion object {
        const val UPDATE_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
        const val SWITCH_INDICATOR_DELAY_MS = 300L
        const val SWITCH_TIMEOUT_MS = 10_000L
    }
}
