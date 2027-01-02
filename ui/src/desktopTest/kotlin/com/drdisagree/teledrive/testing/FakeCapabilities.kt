package com.drdisagree.teledrive.testing

import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities

internal class FakeCapabilities(override val usesPointerSelection: Boolean) : PlatformCapabilities {
    override val supportsAutoBackup = false
    override val supportsBackupConditions = false
    override val supportsNotificationSettings = false
    override val detectsMeteredNetworks = false
    override val supportsBackgroundPlayback = false
    override val supportsStartWithComputer = false
    override val requiresPermissions = false
    override val supportsPullToRefresh = false
    override val supportsAppLock = false
    override val usesRemoteControl = false
    override val supportsScreenCaptureBlocking = false
    override val supportsDynamicColor = false
}
