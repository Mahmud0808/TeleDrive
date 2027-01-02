package com.drdisagree.teledrive.presentation.settings

import com.drdisagree.teledrive.core.permissions.AppPermission
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities

data class SettingsSearchContext(
    val preferences: UserPreferences,
    val capabilities: PlatformCapabilities,
    val canEdit: Boolean,
    val currentDrive: DriveChannel?,
    val downloadLocationConfigurable: Boolean,
    val revealsDebugLog: Boolean,
    val hasLauncherIconOptions: Boolean,
    val liquidGlassSupported: Boolean,
    val requestablePermissions: Set<AppPermission>,
    val notificationsGranted: Boolean
)
