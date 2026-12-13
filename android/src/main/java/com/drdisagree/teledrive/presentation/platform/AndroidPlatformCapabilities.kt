package com.drdisagree.teledrive.presentation.platform

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

class AndroidPlatformCapabilities(context: Context) : PlatformCapabilities {

    override val supportsAutoBackup: Boolean = true

    override val supportsBackupConditions: Boolean = true

    override val supportsNotificationSettings: Boolean = true

    override val detectsMeteredNetworks: Boolean = true

    override val supportsBackgroundPlayback: Boolean = true

    override val supportsStartWithComputer: Boolean = false

    override val requiresPermissions: Boolean = true

    override val supportsAppLock: Boolean = true

    override val supportsScreenCaptureBlocking: Boolean = true

    override val supportsDynamicColor: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    override val usesPointerSelection: Boolean = false

    override val usesRemoteControl: Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

    override val supportsPullToRefresh: Boolean = !usesRemoteControl
}
