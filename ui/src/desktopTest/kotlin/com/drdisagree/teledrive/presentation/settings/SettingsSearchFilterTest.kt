package com.drdisagree.teledrive.presentation.settings

import com.drdisagree.teledrive.core.permissions.AppPermission
import com.drdisagree.teledrive.domain.model.AutoDownload
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.model.ViewMode
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.settings_auto_download_wifi_only
import com.drdisagree.teledrive.resources.settings_auto_lock
import com.drdisagree.teledrive.resources.settings_back_new_files_instantly
import com.drdisagree.teledrive.resources.settings_back_new_media_instantly
import com.drdisagree.teledrive.resources.settings_backup_results
import com.drdisagree.teledrive.resources.settings_change_passphrase
import com.drdisagree.teledrive.resources.settings_compact_layout
import com.drdisagree.teledrive.resources.settings_download_location
import com.drdisagree.teledrive.resources.settings_download_location_reset
import com.drdisagree.teledrive.resources.settings_encrypt_uploads
import com.drdisagree.teledrive.resources.settings_gallery_grid_columns
import com.drdisagree.teledrive.resources.settings_grid_columns
import com.drdisagree.teledrive.resources.settings_liquid_glass
import com.drdisagree.teledrive.resources.settings_liquid_glass_battery_saver
import com.drdisagree.teledrive.resources.settings_pure_black
import com.drdisagree.teledrive.resources.settings_section_backup_title
import com.drdisagree.teledrive.resources.settings_section_notifications_title
import com.drdisagree.teledrive.resources.settings_section_permissions_title
import com.drdisagree.teledrive.resources.settings_section_storage_title
import com.drdisagree.teledrive.resources.settings_set_passphrase
import com.drdisagree.teledrive.resources.settings_share_debug_log
import com.drdisagree.teledrive.resources.settings_show_debug_log
import com.drdisagree.teledrive.resources.settings_start_with_computer
import com.drdisagree.teledrive.resources.settings_wi_fi_only
import com.drdisagree.teledrive.resources.settings_hides_app_screenshots_screen
import com.drdisagree.teledrive.resources.settings_block_screenshots
import com.drdisagree.teledrive.resources.settings_app_icon
import com.drdisagree.teledrive.resources.permission_notifications_title
import com.drdisagree.teledrive.resources.permission_photos_title
import org.jetbrains.compose.resources.StringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchFilterTest {

    private val defaultStrings: Map<StringResource, String> = mapOf(
        Res.string.settings_section_backup_title to "Backup",
        Res.string.settings_section_storage_title to "Storage",
        Res.string.settings_section_notifications_title to "Notifications",
        Res.string.settings_section_permissions_title to "Permissions",
        Res.string.settings_pure_black to "Pure black",
        Res.string.settings_block_screenshots to "Block screenshots",
        Res.string.settings_hides_app_screenshots_screen to "Hides the app from recents",
        Res.string.settings_back_new_media_instantly to "Back up new media instantly",
        Res.string.settings_back_new_files_instantly to "Back up new files instantly",
        Res.string.settings_start_with_computer to "Start with computer",
        Res.string.settings_wi_fi_only to "Wi-Fi only",
        Res.string.settings_download_location to "Download location",
        Res.string.settings_download_location_reset to "Reset download location",
        Res.string.settings_auto_download_wifi_only to "Auto-download on Wi-Fi only",
        Res.string.settings_app_icon to "App icon",
        Res.string.settings_liquid_glass to "Liquid Glass",
        Res.string.settings_liquid_glass_battery_saver to "Battery saver",
        Res.string.settings_grid_columns to "Grid columns",
        Res.string.settings_gallery_grid_columns to "Gallery grid columns",
        Res.string.settings_compact_layout to "Compact layout",
        Res.string.settings_backup_results to "Backup results",
        Res.string.settings_auto_lock to "Auto-lock",
        Res.string.settings_encrypt_uploads to "Encrypt uploads",
        Res.string.settings_change_passphrase to "Change passphrase",
        Res.string.settings_set_passphrase to "Set passphrase",
        Res.string.settings_show_debug_log to "Show debug log",
        Res.string.settings_share_debug_log to "Share debug log",
        Res.string.permission_notifications_title to "Notifications",
        Res.string.permission_photos_title to "Photos"
    )

    private val resolver: (StringResource) -> String = { res -> defaultStrings[res] ?: res.key }

    private fun capabilities(
        supportsAutoBackup: Boolean = true,
        supportsBackupConditions: Boolean = true,
        supportsNotificationSettings: Boolean = true,
        detectsMeteredNetworks: Boolean = true,
        supportsBackgroundPlayback: Boolean = true,
        supportsStartWithComputer: Boolean = false,
        requiresPermissions: Boolean = true,
        supportsAppLock: Boolean = true,
        supportsScreenCaptureBlocking: Boolean = true
    ) = object : PlatformCapabilities {
        override val supportsAutoBackup = supportsAutoBackup
        override val supportsBackupConditions = supportsBackupConditions
        override val supportsNotificationSettings = supportsNotificationSettings
        override val detectsMeteredNetworks = detectsMeteredNetworks
        override val supportsBackgroundPlayback = supportsBackgroundPlayback
        override val supportsStartWithComputer = supportsStartWithComputer
        override val requiresPermissions = requiresPermissions
        override val supportsPullToRefresh = false
        override val supportsAppLock = supportsAppLock
        override val supportsScreenCaptureBlocking = supportsScreenCaptureBlocking
        override val supportsDynamicColor = false
        override val usesPointerSelection = false
        override val usesRemoteControl = false
    }

    private fun context(
        preferences: UserPreferences = UserPreferences(),
        capabilities: PlatformCapabilities = capabilities(),
        currentDrive: DriveChannel? = null,
        downloadLocationConfigurable: Boolean = false,
        revealsDebugLog: Boolean = false,
        hasLauncherIconOptions: Boolean = true,
        liquidGlassSupported: Boolean = true,
        requestablePermissions: Set<AppPermission> = AppPermission.entries.toSet(),
        notificationsGranted: Boolean = false
    ) = SettingsSearchContext(
        preferences = preferences,
        capabilities = capabilities,
        canEdit = true,
        currentDrive = currentDrive,
        downloadLocationConfigurable = downloadLocationConfigurable,
        revealsDebugLog = revealsDebugLog,
        hasLauncherIconOptions = hasLauncherIconOptions,
        liquidGlassSupported = liquidGlassSupported,
        requestablePermissions = requestablePermissions,
        notificationsGranted = notificationsGranted
    )

    @Test
    fun `blank query and unmatched query return empty results`() {
        assertTrue(filterSettings("   ", context(), resolver).isEmpty)
        assertTrue(filterSettings("zzznope", context(), resolver).isEmpty)
    }

    @Test
    fun `matches title case-insensitively and trimmed`() {
        val result = filterSettings("  PURE BLACK  ", context(), resolver)
        assertEquals(listOf(SettingsSearchEntry.PURE_BLACK), result.entries)
        assertTrue(result.sections.isEmpty())
    }

    @Test
    fun `matches summary text`() {
        val result = filterSettings("recents", context(), resolver)
        assertEquals(listOf(SettingsSearchEntry.BLOCK_SCREENSHOTS), result.entries)
    }

    @Test
    fun `matches resolved non-english strings`() {
        val indonesian: (StringResource) -> String = { res ->
            if (res == Res.string.settings_pure_black) "Hitam pekat" else resolver(res)
        }
        val result = filterSettings("pekat", context(), indonesian)
        assertEquals(listOf(SettingsSearchEntry.PURE_BLACK), result.entries)
        assertTrue(filterSettings("pure black", context(), indonesian).isEmpty)
    }

    @Test
    fun `section match returns section plus only individually matching entries`() {
        val result = filterSettings("storage", context(), resolver)
        assertEquals(listOf(SettingsSectionType.STORAGE), result.sections)
        assertFalse(SettingsSearchEntry.CLEAR_CACHE in result.entries)
        assertTrue(filterSettings("display", context(), resolver).isEmpty)
    }

    @Test
    fun `hidden sections and their entries are excluded`() {
        val desktopCtx = context(
            capabilities = capabilities(
                supportsNotificationSettings = false,
                requiresPermissions = false,
                supportsAutoBackup = false
            )
        )
        assertTrue(filterSettings("notifications", desktopCtx, resolver).isEmpty)
        assertTrue(filterSettings("photos", desktopCtx, resolver).isEmpty)
        assertTrue(filterSettings("backup", desktopCtx, resolver).isEmpty)
        assertTrue(filterSettings("backup results", desktopCtx, resolver).isEmpty)
    }

    @Test
    fun `switched titles expose only the active variant`() {
        val desktopCtx = context(
            preferences = UserPreferences(autoBackupEnabled = true, debugLogging = true),
            capabilities = capabilities(supportsBackupConditions = false, supportsStartWithComputer = true),
            revealsDebugLog = true
        )
        assertEquals(
            listOf(SettingsSearchEntry.INSTANT_BACKUP_FILES),
            filterSettings("instant", desktopCtx, resolver).entries
        )
        assertEquals(
            listOf(SettingsSearchEntry.SHOW_DEBUG_LOG),
            filterSettings("debug log", desktopCtx, resolver).entries
        )

        val androidCtx = context(
            preferences = UserPreferences(autoBackupEnabled = true, debugLogging = true),
            capabilities = capabilities(supportsBackupConditions = true, supportsStartWithComputer = false),
            revealsDebugLog = false
        )
        assertEquals(
            listOf(SettingsSearchEntry.INSTANT_BACKUP_MEDIA),
            filterSettings("instant", androidCtx, resolver).entries
        )
        assertEquals(
            listOf(SettingsSearchEntry.SHARE_DEBUG_LOG),
            filterSettings("debug log", androidCtx, resolver).entries
        )
    }

    private val offContext
        get() = context(
            preferences = UserPreferences(
                autoBackupEnabled = false,
                downloadDirectory = null,
                autoDownloadLimitMb = AutoDownload.OFF,
                liquidGlass = false,
                viewMode = ViewMode.GRID,
                galleryViewMode = ViewMode.GRID,
                appLockEnabled = false,
                debugLogging = false
            ),
            currentDrive = null,
            downloadLocationConfigurable = false,
            hasLauncherIconOptions = false,
            liquidGlassSupported = false,
            notificationsGranted = true
        )

    private val testDrive = DriveChannel(
        chatId = 1L,
        title = "Main",
        fileCount = 0,
        remoteFileCount = 0,
        storedBytes = 0L,
        backupFolders = emptySet(),
        encryptUploads = true,
        keyReady = true,
        photoPath = null,
        isActive = true,
        isIndexed = true,
        lastOpenedAt = 0L
    )

    @Test
    fun `disabled preference and drive entries are excluded`() {
        val offCtx = offContext
        assertTrue(filterSettings("start with computer", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("download location", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("auto-download on wi-fi", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("app icon", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("liquid glass", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("battery saver", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("compact layout", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("auto-lock", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("encrypt uploads", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("passphrase", offCtx, resolver).isEmpty)
        assertTrue(filterSettings("debug log", offCtx, resolver).isEmpty)
        assertFalse(
            SettingsSearchEntry.NOTIFICATION_PERMISSION in filterSettings("notifications", offCtx, resolver).entries
        )
    }

    @Test
    fun `enabled preference and drive entries are included`() {
        val onCtx = offContext.copy(
            preferences = offContext.preferences.copy(
                downloadDirectory = "/tmp",
                autoDownloadLimitMb = 10,
                liquidGlass = true,
                viewMode = ViewMode.LIST,
                appLockEnabled = true
            ),
            currentDrive = testDrive,
            downloadLocationConfigurable = true,
            liquidGlassSupported = true
        )

        assertTrue(
            SettingsSearchEntry.DOWNLOAD_LOCATION_RESET in
                filterSettings("download location", onCtx, resolver).entries
        )
        assertTrue(
            SettingsSearchEntry.AUTO_DOWNLOAD_WIFI_ONLY in
                filterSettings("auto-download on wi-fi", onCtx, resolver).entries
        )
        assertTrue(
            SettingsSearchEntry.LIQUID_GLASS_BATTERY_SAVER in
                filterSettings("battery saver", onCtx, resolver).entries
        )
        assertTrue(
            SettingsSearchEntry.COMPACT_LAYOUT in
                filterSettings("compact layout", onCtx, resolver).entries
        )
        assertTrue(
            SettingsSearchEntry.AUTO_LOCK in
                filterSettings("auto-lock", onCtx, resolver).entries
        )
        assertEquals(
            listOf(SettingsSearchEntry.CHANGE_PASSPHRASE),
            filterSettings("passphrase", onCtx, resolver).entries
        )
        assertTrue(
            SettingsSearchEntry.ENCRYPT_UPLOADS in
                filterSettings("encrypt uploads", onCtx, resolver).entries
        )

        val needsKeyCtx = onCtx.copy(currentDrive = testDrive.copy(keyReady = false))
        assertEquals(
            listOf(SettingsSearchEntry.SET_PASSPHRASE),
            filterSettings("passphrase", needsKeyCtx, resolver).entries
        )
    }
}
