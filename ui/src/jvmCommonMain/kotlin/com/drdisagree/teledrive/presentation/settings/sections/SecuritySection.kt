package com.drdisagree.teledrive.presentation.settings.sections

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.NoPhotography
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.components.ChoiceDialog
import com.drdisagree.teledrive.presentation.platform.LocalDeviceOwnerGate
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.settings.KeyBackupDialog
import com.drdisagree.teledrive.presentation.settings.KeyHint
import com.drdisagree.teledrive.presentation.settings.KeyRestoreDialog
import com.drdisagree.teledrive.presentation.settings.SettingsClickRow
import com.drdisagree.teledrive.presentation.settings.SettingsGroup
import com.drdisagree.teledrive.presentation.settings.SettingsSwitchRow
import com.drdisagree.teledrive.presentation.settings.SettingsUiState
import com.drdisagree.teledrive.presentation.settings.SettingsViewModel
import com.drdisagree.teledrive.presentation.settings.components.KeyBackupWarning
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.lock_timeout_labels
import com.drdisagree.teledrive.resources.settings_app_lock
import com.drdisagree.teledrive.resources.settings_auto_lock
import com.drdisagree.teledrive.resources.settings_block_screenshots
import com.drdisagree.teledrive.resources.settings_block_screenshots_app_lock
import com.drdisagree.teledrive.resources.settings_change_passphrase
import com.drdisagree.teledrive.resources.settings_confirm_removing_lock
import com.drdisagree.teledrive.resources.settings_drive_own_key
import com.drdisagree.teledrive.resources.settings_encrypt_thumbnails
import com.drdisagree.teledrive.resources.settings_encrypt_uploads
import com.drdisagree.teledrive.resources.settings_encryption_stays_off
import com.drdisagree.teledrive.resources.settings_files_sealed_leaving_device
import com.drdisagree.teledrive.resources.settings_group_encryption
import com.drdisagree.teledrive.resources.settings_group_privacy
import com.drdisagree.teledrive.resources.settings_hides_app_screenshots_screen
import com.drdisagree.teledrive.resources.settings_key_backup_check_failed
import com.drdisagree.teledrive.resources.settings_key_backup_stored
import com.drdisagree.teledrive.resources.settings_key_on_device
import com.drdisagree.teledrive.resources.settings_looking_for_key_backup
import com.drdisagree.teledrive.resources.settings_no_key_backup_found
import com.drdisagree.teledrive.resources.settings_protects_cached_previews_device
import com.drdisagree.teledrive.resources.settings_require_fingerprint_screen_lock
import com.drdisagree.teledrive.resources.settings_required_before_encrypt
import com.drdisagree.teledrive.resources.settings_restore_encryption_key
import com.drdisagree.teledrive.resources.settings_set_passphrase
import com.drdisagree.teledrive.resources.settings_turn_off_app_lock
import com.drdisagree.teledrive.resources.settings_unlock_files_encrypted_earlier
import com.drdisagree.teledrive.resources.settings_hidden_lock
import com.drdisagree.teledrive.resources.settings_hidden_lock_subtitle
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SecuritySection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val encryptionOffMessage = UiText.Resource(Res.string.settings_encryption_stays_off)
    val prefs = state.preferences
    val deviceOwnerGate = LocalDeviceOwnerGate.current
    val keyBackupWorking by viewModel.keyBackupWorking.collectAsStateWithLifecycle()
    val lockPromptTitle = stringResource(Res.string.settings_turn_off_app_lock)
    val hiddenLockTitle = stringResource(Res.string.settings_hidden_lock)
    val lockPromptSubtitle = stringResource(Res.string.settings_confirm_removing_lock)

    var showLockTimeoutDialog by remember { mutableStateOf(false) }
    var showKeyBackupDialog by remember { mutableStateOf(false) }
    var showKeyRestoreDialog by remember { mutableStateOf(false) }

    val keyHint by viewModel.keyHint.collectAsStateWithLifecycle()
    var enablingEncryption by remember { mutableStateOf(false) }

    val drive by viewModel.currentDrive.collectAsStateWithLifecycle()
    val encrypting = drive?.encryptUploads == true
    val keyReady = drive?.keyReady == true
    val hasLockedFiles = (drive?.lockedFiles ?: 0) > 0
    var checkingBackup by remember { mutableStateOf(false) }

    val needKey: (Boolean) -> Unit = { enable ->
        enablingEncryption = enable
        checkingBackup = true
        if (keyHint == KeyHint.Failed || keyHint == KeyHint.Unknown) viewModel.loadKeyHint()
    }

    LaunchedEffect(drive?.chatId, keyReady, hasLockedFiles) {
        if (drive != null && !keyReady) viewModel.loadKeyHint()
    }

    LaunchedEffect(checkingBackup, keyHint) {
        if (!checkingBackup) return@LaunchedEffect

        when (keyHint) {
            is KeyHint.Loaded -> {
                checkingBackup = false
                showKeyRestoreDialog = true
            }

            KeyHint.Missing, KeyHint.Failed -> {
                checkingBackup = false
                showKeyBackupDialog = drive?.owned == true
            }

            KeyHint.Unknown, KeyHint.Loading -> Unit
        }
    }

    if (showKeyBackupDialog) {
        KeyBackupDialog(
            working = keyBackupWorking,
            changing = keyReady,
            onConfirm = { passphrase, hint ->
                showKeyBackupDialog = false
                viewModel.backUpEncryptionKey(passphrase, hint, enablingEncryption)
                enablingEncryption = false
            },
            onDismiss = {
                showKeyBackupDialog = false
                if (enablingEncryption) {
                    enablingEncryption = false
                    viewModel.notify(encryptionOffMessage)
                }
            }
        )
    }

    if (showKeyRestoreDialog) {
        KeyRestoreDialog(
            working = keyBackupWorking,
            hint = keyHint,
            onConfirm = { passphrase ->
                showKeyRestoreDialog = false
                viewModel.restoreEncryptionKey(passphrase, enablingEncryption)
                enablingEncryption = false
            },
            onDismiss = {
                showKeyRestoreDialog = false
                if (enablingEncryption) {
                    enablingEncryption = false
                    viewModel.notify(encryptionOffMessage)
                }
            }
        )
    }

    if (encrypting && !keyReady && drive?.owned == true) {
        KeyBackupWarning(onSetPassphrase = { if (!checkingBackup) needKey(false) })
        Spacer(Modifier.height(12.dp))
    }

    if (showLockTimeoutDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_auto_lock),
            options = lockTimeoutOptions.map { it to lockTimeoutLabel(it) },
            selected = prefs.autoLockTimeoutMinutes,
            onSelect = { minutes ->
                showLockTimeoutDialog = false
                viewModel.update { it.copy(autoLockTimeoutMinutes = minutes) }
            },
            onDismiss = { showLockTimeoutDialog = false }
        )
    }

    val capabilities = LocalPlatformCapabilities.current

    SettingsGroup(stringResource(Res.string.settings_group_privacy)) {
        add(visible = capabilities.supportsAppLock) {
            SettingsSwitchRow(
                icon = Icons.Filled.Lock,
                title = stringResource(Res.string.settings_app_lock),
                subtitle = stringResource(Res.string.settings_require_fingerprint_screen_lock),
                checked = prefs.appLockEnabled,
                onChange = { value ->
                    if (value) {
                        viewModel.update { it.copy(appLockEnabled = true) }
                    } else {
                        deviceOwnerGate.require(
                            title = lockPromptTitle,
                            subtitle = lockPromptSubtitle,
                            onDenied = { error ->
                                error?.let { viewModel.notify(UiText.Plain(it)) }
                            }
                        ) {
                            viewModel.update { it.copy(appLockEnabled = false) }
                        }
                    }
                }
            )
        }

        add(visible = capabilities.supportsAppLock && prefs.appLockEnabled) {
            SettingsClickRow(
                icon = Icons.Filled.LockClock,
                title = stringResource(Res.string.settings_auto_lock),
                subtitle = lockTimeoutLabel(prefs.autoLockTimeoutMinutes),
                onClick = { showLockTimeoutDialog = true }
            )
        }

        add(visible = capabilities.supportsAppLock) {
            SettingsSwitchRow(
                icon = Icons.Filled.VisibilityOff,
                title = hiddenLockTitle,
                subtitle = stringResource(Res.string.settings_hidden_lock_subtitle),
                checked = prefs.hiddenLockEnabled,
                onChange = { value ->
                    if (value) {
                        viewModel.update { it.copy(hiddenLockEnabled = true) }
                    } else {
                        deviceOwnerGate.require(
                            title = hiddenLockTitle,
                            subtitle = lockPromptSubtitle,
                            onDenied = { error ->
                                error?.let { viewModel.notify(UiText.Plain(it)) }
                            }
                        ) {
                            viewModel.update { it.copy(hiddenLockEnabled = false) }
                        }
                    }
                }
            )
        }

        add(visible = capabilities.supportsScreenCaptureBlocking) {
            SettingsSwitchRow(
                icon = Icons.Filled.NoPhotography,
                title = stringResource(Res.string.settings_block_screenshots),
                subtitle = if (prefs.appLockEnabled) {
                    stringResource(Res.string.settings_block_screenshots_app_lock)
                } else {
                    stringResource(Res.string.settings_hides_app_screenshots_screen)
                },
                checked = prefs.blockScreenCapture || prefs.appLockEnabled,
                enabled = !prefs.appLockEnabled,
                onChange = { value ->
                    viewModel.update { it.copy(blockScreenCapture = value) }
                }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.Image,
                title = stringResource(Res.string.settings_encrypt_thumbnails),
                subtitle = stringResource(Res.string.settings_protects_cached_previews_device),
                checked = prefs.encryptThumbnails,
                onChange = { value ->
                    viewModel.update { it.copy(encryptThumbnails = value) }
                }
            )
        }
    }

    val current = drive ?: return

    SettingsGroup(stringResource(Res.string.settings_group_encryption)) {
        add(visible = current.owned) {
            SettingsSwitchRow(
                icon = Icons.Filled.EnhancedEncryption,
                title = stringResource(Res.string.settings_encrypt_uploads),
                subtitle = stringResource(Res.string.settings_files_sealed_leaving_device),
                checked = encrypting,
                enabled = !checkingBackup,
                onChange = { value ->
                    if (value) {
                        if (keyReady) viewModel.enableEncryption() else needKey(true)
                    } else {
                        viewModel.disableEncryption()
                    }
                }
            )
        }

        add(visible = current.owned && (encrypting || current.ownKey)) {
            SettingsClickRow(
                icon = Icons.Filled.Password,
                title = if (keyReady) {
                    stringResource(Res.string.settings_change_passphrase)
                } else {
                    stringResource(Res.string.settings_set_passphrase)
                },
                subtitle = when {
                    current.ownKey -> stringResource(Res.string.settings_drive_own_key)
                    keyReady -> stringResource(Res.string.settings_key_backup_stored)
                    else -> stringResource(Res.string.settings_required_before_encrypt)
                },
                onClick = {
                    if (keyReady) {
                        enablingEncryption = false
                        showKeyBackupDialog = true
                    } else if (!checkingBackup) {
                        needKey(false)
                    }
                }
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.SettingsBackupRestore,
                title = stringResource(Res.string.settings_restore_encryption_key),
                subtitle = when {
                    keyReady -> stringResource(Res.string.settings_key_on_device)
                    keyHint is KeyHint.Loaded ->
                        stringResource(Res.string.settings_unlock_files_encrypted_earlier)

                    keyHint == KeyHint.Missing ->
                        stringResource(Res.string.settings_no_key_backup_found)

                    keyHint == KeyHint.Failed ->
                        stringResource(Res.string.settings_key_backup_check_failed)

                    else -> stringResource(Res.string.settings_looking_for_key_backup)
                },
                enabled = !keyReady && (keyHint is KeyHint.Loaded || keyHint == KeyHint.Failed),
                onClick = {
                    if (keyHint == KeyHint.Failed) {
                        viewModel.loadKeyHint()
                    } else {
                        enablingEncryption = false
                        showKeyRestoreDialog = true
                    }
                }
            )
        }
    }
}

private val lockTimeoutOptions = listOf(0, 1, 5, 10, 15, 30)

@Composable
private fun lockTimeoutLabel(minutes: Int): String =
    labelFor(Res.array.lock_timeout_labels, lockTimeoutOptions, minutes) { "$it min" }
