package com.drdisagree.teledrive.desktop

import com.drdisagree.teledrive.desktop.network.DesktopNetworkMonitor
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities

class DesktopPlatformCapabilities(networkMonitor: DesktopNetworkMonitor) : PlatformCapabilities {

    override val supportsAutoBackup: Boolean = true

    override val supportsBackupConditions: Boolean = false

    override val supportsNotificationSettings: Boolean = false

    override val detectsMeteredNetworks: Boolean = networkMonitor.detectsMetered

    override val supportsBackgroundPlayback: Boolean = false

    override val supportsStartWithComputer: Boolean = true

    override val requiresPermissions: Boolean = false

    override val supportsPullToRefresh: Boolean = false

    override val supportsAppLock: Boolean = false

    override val supportsScreenCaptureBlocking: Boolean = false

    override val supportsDynamicColor: Boolean = false

    override val usesRemoteControl: Boolean = false

    override val usesPointerSelection: Boolean = true
}
