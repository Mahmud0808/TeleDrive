package com.drdisagree.teledrive.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.drdisagree.teledrive.core.permissions.AppPermission
import com.drdisagree.teledrive.presentation.platform.LocalPermissionRequester
import com.drdisagree.teledrive.presentation.settings.SettingsGroup
import com.drdisagree.teledrive.presentation.settings.SettingsSwitchRow
import com.drdisagree.teledrive.presentation.settings.SettingsUiState
import com.drdisagree.teledrive.presentation.settings.SettingsViewModel
import com.drdisagree.teledrive.presentation.settings.components.PermissionRow
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.settings_backup_results
import com.drdisagree.teledrive.resources.settings_failures
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NotificationsSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val prefs = state.preferences
    val permissionChecker = viewModel.permissionChecker
    val permissionRequester = LocalPermissionRequester.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var allowed by remember { mutableStateOf(permissionChecker.isGranted(AppPermission.NOTIFICATIONS)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                allowed = permissionChecker.isGranted(AppPermission.NOTIFICATIONS)
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SettingsGroup {
        add(visible = !allowed && permissionChecker.isRequestable(AppPermission.NOTIFICATIONS)) {
            PermissionRow(
                permission = AppPermission.NOTIFICATIONS,
                granted = false,
                onClick = {
                    permissionRequester.request(listOf(AppPermission.NOTIFICATIONS)) {
                        allowed = permissionChecker.isGranted(AppPermission.NOTIFICATIONS)
                    }
                }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.Notifications,
                title = stringResource(Res.string.settings_backup_results),
                checked = prefs.backupNotifications,
                onChange = { value ->
                    viewModel.update { it.copy(backupNotifications = value) }
                }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.ErrorOutline,
                title = stringResource(Res.string.settings_failures),
                checked = prefs.failureNotifications,
                onChange = { value ->
                    viewModel.update { it.copy(failureNotifications = value) }
                }
            )
        }
    }
}
