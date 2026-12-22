package com.drdisagree.teledrive.presentation.settings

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
import com.drdisagree.teledrive.core.permissions.PermissionChecker
import com.drdisagree.teledrive.presentation.platform.LocalPermissionRequester
import com.drdisagree.teledrive.presentation.platform.LocalSystemScreens
import com.drdisagree.teledrive.presentation.settings.components.PermissionRow

/**
 * Falls back to the app's settings page once the system stops showing the dialog, the only way back
 * from a permanent denial.
 */
@Composable
fun PermissionsSection(permissionChecker: PermissionChecker) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var statuses by remember { mutableStateOf(permissionChecker.statuses()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                statuses = permissionChecker.statuses()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionRequester = LocalPermissionRequester.current
    val systemScreens = LocalSystemScreens.current

    SettingsGroup {
        AppPermission.entries.forEach { permission ->
            val granted = statuses[permission] == true
            add(visible = permissionChecker.isRequestable(permission)) {
                PermissionRow(
                    permission = permission,
                    granted = granted,
                    onClick = {
                        when {
                            granted -> systemScreens.openAppSettings()
                            permission == AppPermission.UNRESTRICTED_BATTERY ->
                                systemScreens.openBatteryOptimization()

                            permission.isSpecialAccess -> systemScreens.openAllFilesAccess()
                            else -> permissionRequester.request(listOf(permission)) {
                                statuses = permissionChecker.statuses()
                            }
                        }
                    }
                )
            }
        }
    }
}
