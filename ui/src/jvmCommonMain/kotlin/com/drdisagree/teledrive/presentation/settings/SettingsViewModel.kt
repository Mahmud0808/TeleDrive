package com.drdisagree.teledrive.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.DeleteConsentRequest
import com.drdisagree.teledrive.core.files.SpaceCleanupScheduler
import com.drdisagree.teledrive.core.logging.DebugLogRecorder
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.permissions.PermissionChecker
import com.drdisagree.teledrive.core.power.PowerMonitor
import com.drdisagree.teledrive.core.telegram.TelegramConnectionState
import com.drdisagree.teledrive.core.telegram.TelegramUser
import com.drdisagree.teledrive.core.transfer.BackupGate
import com.drdisagree.teledrive.core.transfer.MaintenanceScheduler
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.core.update.AppUpdater
import com.drdisagree.teledrive.core.update.UpdateChecker
import com.drdisagree.teledrive.core.update.UpdateSession
import com.drdisagree.teledrive.data.repository.LocalDataWiper
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.CacheRepository
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.KeyBackupRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.domain.repository.TelegramAuthRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.presentation.files.ShareRequest
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.about_no_update
import com.drdisagree.teledrive.resources.about_update_check_failed
import com.drdisagree.teledrive.resources.files_removed_local_copies
import com.drdisagree.teledrive.resources.message_backing_up_new_folder
import com.drdisagree.teledrive.resources.message_cache_cleared
import com.drdisagree.teledrive.resources.message_key_backup_saved
import com.drdisagree.teledrive.resources.message_key_restored
import com.drdisagree.teledrive.resources.message_rebuild_done
import com.drdisagree.teledrive.resources.message_thumbnails_cleared
import com.drdisagree.teledrive.resources.message_wrong_passphrase
import com.drdisagree.teledrive.resources.rebuild_locked_files
import com.drdisagree.teledrive.resources.settings_debug_log_empty
import com.drdisagree.teledrive.resources.settings_free_up_none
import com.drdisagree.teledrive.resources.settings_free_up_space_started
import com.drdisagree.teledrive.resources.settings_nothing_to_remove
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val telegramAuthRepository: TelegramAuthRepository,
    private val cacheRepository: CacheRepository,
    private val fileRepository: FileRepository,
    private val keyBackupRepository: KeyBackupRepository,
    private val syncRepository: SyncRepository,
    private val localDataWiper: LocalDataWiper,
    private val channelRepository: ChannelRepository,
    private val backupRepository: BackupRepository,
    private val maintenanceScheduler: MaintenanceScheduler,
    private val transferScheduler: TransferScheduler,
    val permissionChecker: PermissionChecker,
    private val updateChecker: UpdateChecker,
    private val appUpdater: AppUpdater,
    private val debugLogRecorder: DebugLogRecorder,
    private val spaceCleanupScheduler: SpaceCleanupScheduler,
    private val transferRepository: TransferRepository,
    private val networkMonitor: NetworkMonitor,
    private val powerMonitor: PowerMonitor
) : ViewModel() {

    private val user = MutableStateFlow<TelegramUser?>(null)

    private val _checkingForUpdate = MutableStateFlow(false)
    val checkingForUpdate: StateFlow<Boolean> = _checkingForUpdate.asStateFlow()

    val updateSession: StateFlow<UpdateSession?> = appUpdater.session

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _shareRequests = MutableSharedFlow<ShareRequest>(extraBufferCapacity = 1)
    val shareRequests = _shareRequests.asSharedFlow()

    private val _keyBackupWorking = MutableStateFlow(false)
    val keyBackupWorking: StateFlow<Boolean> = _keyBackupWorking.asStateFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.preferences,
        user,
        telegramAuthRepository.connectionState,
        cacheRepository.observeStats(),
        syncRepository.syncing
    ) { prefs, currentUser, connection, cacheStats, syncing ->
        SettingsUiState(
            preferences = prefs,
            user = currentUser,
            connection = connection,
            cacheStats = cacheStats,
            syncing = syncing,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    init {
        viewModelScope.launch {
            cacheRepository.refreshStats()
            loadUser()

            telegramAuthRepository.connectionState.collect { state ->
                if (state == TelegramConnectionState.READY && user.value == null) loadUser()
            }
        }
    }

    private suspend fun loadUser() {
        when (val result = telegramAuthRepository.getCurrentUser()) {
            is AppResult.Success -> user.value = result.value
            is AppResult.Failure -> Unit
        }
    }

    fun update(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch {
            val previous = settingsRepository.preferences.first()
            settingsRepository.update(transform)
            val current = settingsRepository.preferences.first()

            if (current.linkPreviews != previous.linkPreviews) {
                cacheRepository.clearLinkThumbnails()
            }

            if (current.allowMeteredTransfers != previous.allowMeteredTransfers) {
                transferScheduler.rekick(current.allowMeteredTransfers)
            } else if (current.backupChargingOnly != previous.backupChargingOnly ||
                current.backupWifiOnly != previous.backupWifiOnly
            ) {
                val hold = BackupGate.hold(
                    current,
                    networkMonitor.currentStatus(),
                    powerMonitor.isCharging()
                )

                if (hold != null) transferRepository.requeueRunningBackups()
                transferScheduler.kick(current.allowMeteredTransfers)
            }

            if (current.updateCheckEnabled != previous.updateCheckEnabled) {
                maintenanceScheduler.scheduleUpdateCheck(current.updateCheckEnabled)
            }

            backupRepository.syncActiveSessionsWithSelection()
            if (current.scheduleKey() != previous.scheduleKey()) rescheduleWork()
        }
    }

    private fun UserPreferences.scheduleKey() = listOf(
        autoBackupEnabled,
        backupIntervalHours,
        backupWifiOnly,
        backupChargingOnly,
        instantBackupEnabled
    )

    private suspend fun scanForNewBackupWork() {
        when (val result = backupRepository.startBackup(BackupTrigger.MANUAL)) {
            is AppResult.Success -> if (result.value.isNotEmpty()) {
                _messages.tryEmit(UiText.Resource(Res.string.message_backing_up_new_folder))
            }

            is AppResult.Failure -> if (result.error == AppError.BackupFoldersUnreadable) {
                _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private suspend fun rescheduleWork() {
        val prefs = settingsRepository.preferences.first()

        maintenanceScheduler.scheduleAll(
            backupEnabled = prefs.autoBackupEnabled && prefs.backupIntervalHours > 0,
            backupIntervalHours = prefs.backupIntervalHours,
            wifiOnly = prefs.backupWifiOnly,
            chargingOnly = prefs.backupChargingOnly,
            instantBackup = prefs.instantBackupEnabled,
            updateChecks = prefs.updateCheckEnabled
        )
    }

    private val activeDrive = settingsRepository.preferences
        .map { it.storageChatId }
        .distinctUntilChanged()
        .flatMapLatest { chatId ->
            channelRepository.observeChannels().map { channels ->
                channels.firstOrNull { it.chatId == chatId }
            }
        }

    val currentDrive: StateFlow<DriveChannel?> = activeDrive
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val driveLoaded: StateFlow<Boolean> = activeDrive
        .map { true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val backupFolders: StateFlow<Set<String>> = activeDrive
        .map { it?.backupFolders.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val pausedBackupFolders: StateFlow<Set<String>> = activeDrive
        .map { it?.pausedBackupFolders.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val replacingBackupFolders: StateFlow<Set<String>> = activeDrive
        .map { it?.replacingBackupFolders.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun addBackupFolder(path: String) {
        editBackupFolders { it + path }
    }

    fun removeBackupFolder(path: String) {
        editBackupFolders { it - path }
    }

    fun setBackupFolderReplacing(path: String, replacing: Boolean) {
        viewModelScope.launch {
            val chatId = settingsRepository.preferences.first().storageChatId ?: return@launch
            channelRepository.setBackupFolderReplacing(chatId, path, replacing)
        }
    }

    fun setBackupFolderPaused(path: String, paused: Boolean) {
        viewModelScope.launch {
            val chatId = settingsRepository.preferences.first().storageChatId ?: return@launch

            channelRepository.setBackupFolderPaused(chatId, path, paused)
            backupRepository.syncActiveSessionsWithSelection()
            rescheduleWork()
            if (!paused) scanForNewBackupWork()
        }
    }

    private fun editBackupFolders(transform: (Set<String>) -> Set<String>) {
        viewModelScope.launch {
            val chatId = settingsRepository.preferences.first().storageChatId ?: return@launch
            val before = channelRepository.backupFolders(chatId)
            val after = transform(before)
            if (after == before) return@launch

            channelRepository.setBackupFolders(chatId, after)
            backupRepository.syncActiveSessionsWithSelection()
            rescheduleWork()
            if ((after - before).isNotEmpty()) scanForNewBackupWork()
        }
    }

    fun notify(message: UiText) {
        _messages.tryEmit(message)
    }

    /**
     * Turns encryption on only after the key backup is saved, so nothing is sealed with an
     * unrecoverable key.
     */
    fun backUpEncryptionKey(passphrase: String, hint: String, enableEncryption: Boolean) {
        val chatId = currentDrive.value?.chatId ?: return
        _keyBackupWorking.value = true

        viewModelScope.launch {
            val result = try {
                keyBackupRepository.createBackup(
                    chatId,
                    passphrase.toCharArray(),
                    hint.takeIf { it.isNotBlank() }
                )
            } finally {
                _keyBackupWorking.value = false
            }

            when (result) {
                is AppResult.Success -> {
                    if (enableEncryption) channelRepository.setEncryptUploads(chatId, true)
                    _messages.tryEmit(UiText.Resource(Res.string.message_key_backup_saved))
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    /** Only callable once a key backup exists. */
    fun enableEncryption() = setEncryptUploads(true)

    fun disableEncryption() = setEncryptUploads(false)

    private fun setEncryptUploads(encrypt: Boolean) {
        val chatId = currentDrive.value?.chatId ?: return
        viewModelScope.launch { channelRepository.setEncryptUploads(chatId, encrypt) }
    }

    private val _keyHint = MutableStateFlow<KeyHint>(KeyHint.Unknown)
    val keyHint: StateFlow<KeyHint> = _keyHint.asStateFlow()
    private var keyHintJob: Job? = null

    fun loadKeyHint() {
        val chatId = currentDrive.value?.chatId ?: return
        keyHintJob?.cancel()
        _keyHint.value = KeyHint.Loading

        keyHintJob = viewModelScope.launch {
            _keyHint.value = when (val result = keyBackupRepository.backupHint(chatId)) {
                is AppResult.Success -> KeyHint.Loaded(result.value)
                is AppResult.Failure -> {
                    if (result.error == AppError.NotFound) KeyHint.Missing else KeyHint.Failed
                }
            }
        }
    }

    fun restoreEncryptionKey(passphrase: String, enableEncryption: Boolean = false) {
        val chatId = currentDrive.value?.chatId ?: return
        _keyBackupWorking.value = true

        viewModelScope.launch {
            val result = try {
                keyBackupRepository.restore(chatId, passphrase.toCharArray())
            } finally {
                _keyBackupWorking.value = false
            }

            when (result) {
                is AppResult.Success -> {
                    if (result.value) {
                        if (enableEncryption) channelRepository.setEncryptUploads(chatId, true)
                        _messages.tryEmit(UiText.Resource(Res.string.message_key_restored))
                        syncRepository.fullResync()
                    } else {
                        _messages.tryEmit(UiText.Resource(Res.string.message_wrong_passphrase))
                    }
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    val reclaimableBytes: StateFlow<Long> = fileRepository.observeReclaimableBytes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _deleteConsentRequests = MutableSharedFlow<DeleteConsentRequest>(extraBufferCapacity = 1)
    val deleteConsentRequests = _deleteConsentRequests.asSharedFlow()

    val indexedSoFar: StateFlow<Int> = syncRepository.indexedSoFar
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun reportNothingToFree() {
        _messages.tryEmit(UiText.Resource(Res.string.settings_free_up_none))
    }

    fun freeUpSpace() {
        if (!fileRepository.needsLocalCopyConsent()) {
            spaceCleanupScheduler.freeUpSpace()
            _messages.tryEmit(UiText.Resource(Res.string.settings_free_up_space_started))
            return
        }

        viewModelScope.launch {
            when (val result = fileRepository.freeUpSpace()) {
                is AppResult.Success -> {
                    val consent = result.value.consentRequest

                    if (consent != null) {
                        _deleteConsentRequests.tryEmit(consent)
                    } else {
                        _messages.tryEmit(
                            if (result.value.deletedCount == 0) {
                                UiText.Resource(Res.string.settings_nothing_to_remove)
                            } else {
                                UiText.PluralResource(
                                    Res.plurals.files_removed_local_copies,
                                    result.value.deletedCount,
                                    result.value.deletedCount
                                )
                            }
                        )
                    }
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            cacheRepository.clearAll()
            _messages.tryEmit(UiText.Resource(Res.string.message_cache_cleared))
        }
    }

    fun clearThumbnails() {
        viewModelScope.launch {
            cacheRepository.clearThumbnails()
            _messages.tryEmit(UiText.Resource(Res.string.message_thumbnails_cleared))
        }
    }

    fun checkForUpdates() {
        if (_checkingForUpdate.value) return

        viewModelScope.launch {
            _checkingForUpdate.value = true

            val release = updateChecker.newerRelease().getOrElse {
                _messages.tryEmit(UiText.Resource(Res.string.about_update_check_failed))
                _checkingForUpdate.value = false
                return@launch
            }

            settingsRepository.update { it.copy(notifiedUpdateVersion = release?.version ?: "") }
            settingsRepository.update { it.copy(lastUpdateCheckAt = System.currentTimeMillis()) }

            if (release == null) {
                appUpdater.cleanupAll()
                _messages.tryEmit(UiText.Resource(Res.string.about_no_update))
            } else {
                appUpdater.offer(release)
            }
            _checkingForUpdate.value = false
        }
    }

    fun openUpdateDialog() = appUpdater.showDialog()

    fun shareDebugLog() {
        viewModelScope.launch {
            val log = withContext(Dispatchers.IO) { debugLogRecorder.export() }

            if (log == null) {
                _messages.tryEmit(UiText.Resource(Res.string.settings_debug_log_empty))
            } else {
                _shareRequests.tryEmit(ShareRequest(listOf(log.absolutePath), "text/plain"))
            }
        }
    }

    fun resync() {
        viewModelScope.launch {
            when (val result = syncRepository.fullResync()) {
                is AppResult.Success -> _messages.tryEmit(
                    if (result.value.lockedFiles > 0) {
                        UiText.PluralResource(Res.plurals.rebuild_locked_files, result.value.lockedFiles,
                            result.value.lockedFiles
                        )
                    } else {
                        UiText.Resource(Res.string.message_rebuild_done,
                            result.value.inserted,
                            result.value.updated,
                            result.value.detachedFromRemote
                        )
                    }
                )

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private val _loggingOut = MutableStateFlow(false)
    val loggingOut: StateFlow<Boolean> = _loggingOut.asStateFlow()

    fun logout(onLoggedOut: () -> Unit) {
        if (_loggingOut.value) return
        _loggingOut.value = true

        viewModelScope.launch {
            try {
                when (val result = telegramAuthRepository.logout()) {
                    is AppResult.Success -> {
                        withContext(NonCancellable) {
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

                        onLoggedOut()
                    }

                    is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
                }
            } finally {
                _loggingOut.value = false
            }
        }
    }
}
