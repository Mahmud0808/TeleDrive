package com.drdisagree.teledrive.presentation.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.NetworkWifi
import androidx.compose.material.icons.filled.NoPhotography
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewComfy
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.drdisagree.teledrive.core.permissions.AppPermission
import com.drdisagree.teledrive.domain.model.AutoDownload
import com.drdisagree.teledrive.domain.model.ViewMode
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.presentation.settings.components.icon
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.about_auto_check
import com.drdisagree.teledrive.resources.about_auto_check_summary
import com.drdisagree.teledrive.resources.about_check_updates
import com.drdisagree.teledrive.resources.about_check_updates_summary
import com.drdisagree.teledrive.resources.about_donate
import com.drdisagree.teledrive.resources.about_donate_summary
import com.drdisagree.teledrive.resources.about_section_project
import com.drdisagree.teledrive.resources.about_section_updates
import com.drdisagree.teledrive.resources.about_source_code
import com.drdisagree.teledrive.resources.about_source_code_summary
import com.drdisagree.teledrive.resources.about_telegram
import com.drdisagree.teledrive.resources.about_telegram_summary
import com.drdisagree.teledrive.resources.common_free_space
import com.drdisagree.teledrive.resources.common_storage_channels
import com.drdisagree.teledrive.resources.permission_all_files_title
import com.drdisagree.teledrive.resources.permission_battery_title
import com.drdisagree.teledrive.resources.permission_notifications_title
import com.drdisagree.teledrive.resources.permission_photos_title
import com.drdisagree.teledrive.resources.permission_videos_title
import com.drdisagree.teledrive.resources.settings_add_another_folder
import com.drdisagree.teledrive.resources.settings_app_icon
import com.drdisagree.teledrive.resources.settings_app_lock
import com.drdisagree.teledrive.resources.settings_archived_shortcut
import com.drdisagree.teledrive.resources.settings_auto_clear_trash
import com.drdisagree.teledrive.resources.settings_auto_download
import com.drdisagree.teledrive.resources.settings_auto_download_wifi_only
import com.drdisagree.teledrive.resources.settings_auto_lock
import com.drdisagree.teledrive.resources.settings_automatic_backup
import com.drdisagree.teledrive.resources.settings_back_new_files_instantly
import com.drdisagree.teledrive.resources.settings_back_new_media_instantly
import com.drdisagree.teledrive.resources.settings_background_playback
import com.drdisagree.teledrive.resources.settings_backup_folders_title
import com.drdisagree.teledrive.resources.settings_backup_interval
import com.drdisagree.teledrive.resources.settings_backup_results
import com.drdisagree.teledrive.resources.settings_block_screenshots
import com.drdisagree.teledrive.resources.settings_cache_limit
import com.drdisagree.teledrive.resources.settings_change_passphrase
import com.drdisagree.teledrive.resources.settings_choose_folder_device
import com.drdisagree.teledrive.resources.settings_clear_cache_action
import com.drdisagree.teledrive.resources.settings_clear_thumbnails_action
import com.drdisagree.teledrive.resources.settings_color_style
import com.drdisagree.teledrive.resources.settings_compact_layout
import com.drdisagree.teledrive.resources.settings_debug_logging
import com.drdisagree.teledrive.resources.settings_delete_after_upload
import com.drdisagree.teledrive.resources.settings_delete_after_upload_summary
import com.drdisagree.teledrive.resources.settings_download_location
import com.drdisagree.teledrive.resources.settings_download_location_default
import com.drdisagree.teledrive.resources.settings_download_location_reset
import com.drdisagree.teledrive.resources.settings_encrypt_thumbnails
import com.drdisagree.teledrive.resources.settings_encrypt_uploads
import com.drdisagree.teledrive.resources.settings_exclusions
import com.drdisagree.teledrive.resources.settings_failures
import com.drdisagree.teledrive.resources.settings_files_folders_skipped_backup
import com.drdisagree.teledrive.resources.settings_files_sealed_leaving_device
import com.drdisagree.teledrive.resources.settings_folder_size_below
import com.drdisagree.teledrive.resources.settings_folder_size_below_subtitle
import com.drdisagree.teledrive.resources.settings_full_names
import com.drdisagree.teledrive.resources.settings_full_names_subtitle
import com.drdisagree.teledrive.resources.settings_gallery_grid_columns
import com.drdisagree.teledrive.resources.settings_gallery_grid_view
import com.drdisagree.teledrive.resources.settings_grid_columns
import com.drdisagree.teledrive.resources.settings_grid_view
import com.drdisagree.teledrive.resources.settings_group_colors
import com.drdisagree.teledrive.resources.settings_group_content
import com.drdisagree.teledrive.resources.settings_group_debugging
import com.drdisagree.teledrive.resources.settings_group_display
import com.drdisagree.teledrive.resources.settings_group_encryption
import com.drdisagree.teledrive.resources.settings_group_files
import com.drdisagree.teledrive.resources.settings_group_layout
import com.drdisagree.teledrive.resources.settings_group_network
import com.drdisagree.teledrive.resources.settings_group_privacy
import com.drdisagree.teledrive.resources.settings_group_rules
import com.drdisagree.teledrive.resources.settings_group_schedule
import com.drdisagree.teledrive.resources.settings_group_space
import com.drdisagree.teledrive.resources.settings_group_transfers
import com.drdisagree.teledrive.resources.settings_hidden_lock
import com.drdisagree.teledrive.resources.settings_hidden_lock_subtitle
import com.drdisagree.teledrive.resources.settings_hidden_shortcut
import com.drdisagree.teledrive.resources.settings_hides_app_screenshots_screen
import com.drdisagree.teledrive.resources.settings_keep_folder_structure
import com.drdisagree.teledrive.resources.settings_keep_folder_structure_summary
import com.drdisagree.teledrive.resources.settings_language
import com.drdisagree.teledrive.resources.settings_link_previews
import com.drdisagree.teledrive.resources.settings_link_previews_subtitle
import com.drdisagree.teledrive.resources.settings_liquid_glass
import com.drdisagree.teledrive.resources.settings_liquid_glass_battery_saver
import com.drdisagree.teledrive.resources.settings_liquid_glass_battery_saver_summary
import com.drdisagree.teledrive.resources.settings_liquid_glass_summary
import com.drdisagree.teledrive.resources.settings_log
import com.drdisagree.teledrive.resources.settings_only_charging
import com.drdisagree.teledrive.resources.settings_parallel_transfers
import com.drdisagree.teledrive.resources.settings_play_videos_load_instead
import com.drdisagree.teledrive.resources.settings_protects_cached_previews_device
import com.drdisagree.teledrive.resources.settings_proxy
import com.drdisagree.teledrive.resources.settings_proxy_subtitle
import com.drdisagree.teledrive.resources.settings_pure_black
import com.drdisagree.teledrive.resources.settings_pure_black_summary
import com.drdisagree.teledrive.resources.settings_rebuild_index_telegram
import com.drdisagree.teledrive.resources.settings_recent_files
import com.drdisagree.teledrive.resources.settings_recent_files_subtitle
import com.drdisagree.teledrive.resources.settings_removes_session_stored_api
import com.drdisagree.teledrive.resources.settings_require_fingerprint_screen_lock
import com.drdisagree.teledrive.resources.settings_restore_encryption_key
import com.drdisagree.teledrive.resources.settings_restores_file_list
import com.drdisagree.teledrive.resources.settings_resume_playback
import com.drdisagree.teledrive.resources.settings_resume_playback_summary
import com.drdisagree.teledrive.resources.settings_retry_attempts
import com.drdisagree.teledrive.resources.settings_set_passphrase
import com.drdisagree.teledrive.resources.settings_share_debug_log
import com.drdisagree.teledrive.resources.settings_share_debug_log_subtitle
import com.drdisagree.teledrive.resources.settings_show_debug_log
import com.drdisagree.teledrive.resources.settings_show_debug_log_subtitle
import com.drdisagree.teledrive.resources.settings_shows_archived_collection_home
import com.drdisagree.teledrive.resources.settings_shows_hidden_collection_home
import com.drdisagree.teledrive.resources.settings_skip_files_larger_than
import com.drdisagree.teledrive.resources.settings_start_with_computer
import com.drdisagree.teledrive.resources.settings_start_with_computer_summary
import com.drdisagree.teledrive.resources.settings_stream_downloading
import com.drdisagree.teledrive.resources.settings_switch_drives_create_another
import com.drdisagree.teledrive.resources.settings_theme
import com.drdisagree.teledrive.resources.settings_tighter_list_rows_without
import com.drdisagree.teledrive.resources.settings_transfers_wi_fi_only
import com.drdisagree.teledrive.resources.settings_transfers_wi_fi_only_summary
import com.drdisagree.teledrive.resources.settings_uploads_new_files_soon
import com.drdisagree.teledrive.resources.settings_uploads_photos_videos_soon
import com.drdisagree.teledrive.resources.settings_wi_fi_only
import com.drdisagree.teledrive.resources.settings_wi_fi_only_summary
import org.jetbrains.compose.resources.StringResource

enum class SettingsSearchEntry(
    val section: SettingsSectionType,
    val icon: ImageVector,
    val titleRes: StringResource,
    val summaryRes: StringResource? = null,
    val groupRes: StringResource? = null,
    val visible: (SettingsSearchContext) -> Boolean = { true }
) {
    REBUILD_INDEX(
        SettingsSectionType.ACCOUNT,
        Icons.Filled.Sync,
        Res.string.settings_rebuild_index_telegram,
        Res.string.settings_restores_file_list
    ),
    STORAGE_CHANNELS(
        SettingsSectionType.ACCOUNT,
        Icons.Filled.Storage,
        Res.string.common_storage_channels,
        Res.string.settings_switch_drives_create_another
    ),
    LOG_OUT(
        SettingsSectionType.ACCOUNT,
        Icons.AutoMirrored.Filled.Logout,
        Res.string.settings_log,
        Res.string.settings_removes_session_stored_api
    ),

    AUTOMATIC_BACKUP(
        SettingsSectionType.BACKUP,
        Icons.Filled.Backup,
        Res.string.settings_automatic_backup,
        groupRes = Res.string.settings_group_schedule
    ),
    INSTANT_BACKUP_MEDIA(
        SettingsSectionType.BACKUP,
        Icons.Filled.Bolt,
        Res.string.settings_back_new_media_instantly,
        Res.string.settings_uploads_photos_videos_soon,
        Res.string.settings_group_schedule,
        { it.preferences.autoBackupEnabled && it.capabilities.supportsBackupConditions }
    ),
    INSTANT_BACKUP_FILES(
        SettingsSectionType.BACKUP,
        Icons.Filled.Bolt,
        Res.string.settings_back_new_files_instantly,
        Res.string.settings_uploads_new_files_soon,
        Res.string.settings_group_schedule,
        { it.preferences.autoBackupEnabled && !it.capabilities.supportsBackupConditions }
    ),
    START_WITH_COMPUTER(
        SettingsSectionType.BACKUP,
        Icons.Filled.PowerSettingsNew,
        Res.string.settings_start_with_computer,
        Res.string.settings_start_with_computer_summary,
        Res.string.settings_group_schedule,
        { it.preferences.autoBackupEnabled && it.capabilities.supportsStartWithComputer }
    ),
    BACKUP_INTERVAL(
        SettingsSectionType.BACKUP,
        Icons.Filled.Schedule,
        Res.string.settings_backup_interval,
        groupRes = Res.string.settings_group_schedule,
        visible = { it.preferences.autoBackupEnabled }
    ),
    BACKUP_WIFI_ONLY(
        SettingsSectionType.BACKUP,
        Icons.Filled.Wifi,
        Res.string.settings_wi_fi_only,
        Res.string.settings_wi_fi_only_summary,
        Res.string.settings_group_rules,
        { it.capabilities.supportsBackupConditions }
    ),
    BACKUP_CHARGING_ONLY(
        SettingsSectionType.BACKUP,
        Icons.Filled.BatteryChargingFull,
        Res.string.settings_only_charging,
        groupRes = Res.string.settings_group_rules,
        visible = { it.capabilities.supportsBackupConditions }
    ),
    BACKUP_SIZE_LIMIT(
        SettingsSectionType.BACKUP,
        Icons.Filled.DataUsage,
        Res.string.settings_skip_files_larger_than,
        groupRes = Res.string.settings_group_rules
    ),
    DELETE_AFTER_UPLOAD(
        SettingsSectionType.BACKUP,
        Icons.Filled.DeleteSweep,
        Res.string.settings_delete_after_upload,
        Res.string.settings_delete_after_upload_summary,
        Res.string.settings_group_rules
    ),
    BACKUP_EXCLUSIONS(
        SettingsSectionType.BACKUP,
        Icons.Filled.Block,
        Res.string.settings_exclusions,
        Res.string.settings_files_folders_skipped_backup,
        Res.string.settings_group_rules
    ),
    BACKUP_FOLDERS(
        SettingsSectionType.BACKUP,
        Icons.Filled.Folder,
        Res.string.settings_backup_folders_title
    ),
    ADD_BACKUP_FOLDER(
        SettingsSectionType.BACKUP,
        Icons.Filled.CreateNewFolder,
        Res.string.settings_add_another_folder,
        Res.string.settings_choose_folder_device,
        Res.string.settings_backup_folders_title
    ),

    DOWNLOAD_LOCATION(
        SettingsSectionType.STORAGE,
        Icons.Filled.FileDownload,
        Res.string.settings_download_location,
        groupRes = Res.string.settings_group_files,
        visible = { it.downloadLocationConfigurable }
    ),
    DOWNLOAD_LOCATION_RESET(
        SettingsSectionType.STORAGE,
        Icons.Filled.RestartAlt,
        Res.string.settings_download_location_reset,
        Res.string.settings_download_location_default,
        Res.string.settings_group_files,
        { it.downloadLocationConfigurable && it.preferences.downloadDirectory != null }
    ),
    KEEP_FOLDER_STRUCTURE(
        SettingsSectionType.STORAGE,
        Icons.Filled.AccountTree,
        Res.string.settings_keep_folder_structure,
        Res.string.settings_keep_folder_structure_summary,
        Res.string.settings_group_files
    ),
    AUTO_DOWNLOAD(
        SettingsSectionType.STORAGE,
        Icons.Filled.Downloading,
        Res.string.settings_auto_download,
        groupRes = Res.string.settings_group_files
    ),
    AUTO_DOWNLOAD_WIFI_ONLY(
        SettingsSectionType.STORAGE,
        Icons.Filled.Wifi,
        Res.string.settings_auto_download_wifi_only,
        groupRes = Res.string.settings_group_files,
        visible = { it.preferences.autoDownloadLimitMb != AutoDownload.OFF }
    ),
    FREE_UP_SPACE(
        SettingsSectionType.STORAGE,
        Icons.Filled.CleaningServices,
        Res.string.common_free_space,
        groupRes = Res.string.settings_group_space
    ),
    CLEAR_CACHE(
        SettingsSectionType.STORAGE,
        Icons.Filled.ClearAll,
        Res.string.settings_clear_cache_action,
        groupRes = Res.string.settings_group_space
    ),
    CLEAR_THUMBNAILS(
        SettingsSectionType.STORAGE,
        Icons.Filled.HideImage,
        Res.string.settings_clear_thumbnails_action,
        groupRes = Res.string.settings_group_space
    ),
    CACHE_LIMIT(
        SettingsSectionType.STORAGE,
        Icons.Filled.SdStorage,
        Res.string.settings_cache_limit,
        groupRes = Res.string.settings_group_space
    ),
    AUTO_CLEAR_TRASH(
        SettingsSectionType.STORAGE,
        Icons.Filled.AutoDelete,
        Res.string.settings_auto_clear_trash,
        groupRes = Res.string.settings_group_space
    ),

    LANGUAGE(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.Language,
        Res.string.settings_language
    ),
    APP_ICON(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.Apps,
        Res.string.settings_app_icon,
        visible = { it.hasLauncherIconOptions }
    ),
    THEME_COLORS(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.ColorLens,
        Res.string.settings_group_colors
    ),
    COLOR_STYLE(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.Palette,
        Res.string.settings_color_style,
        groupRes = Res.string.settings_group_colors
    ),
    THEME(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.Brightness6,
        Res.string.settings_theme,
        groupRes = Res.string.settings_group_display
    ),
    PURE_BLACK(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.Contrast,
        Res.string.settings_pure_black,
        Res.string.settings_pure_black_summary,
        Res.string.settings_group_display
    ),
    LIQUID_GLASS(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.BlurOn,
        Res.string.settings_liquid_glass,
        Res.string.settings_liquid_glass_summary,
        Res.string.settings_group_display,
        { it.liquidGlassSupported }
    ),
    LIQUID_GLASS_BATTERY_SAVER(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.BatterySaver,
        Res.string.settings_liquid_glass_battery_saver,
        Res.string.settings_liquid_glass_battery_saver_summary,
        Res.string.settings_group_display,
        { it.liquidGlassSupported && it.preferences.liquidGlass }
    ),
    GRID_VIEW(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.GridView,
        Res.string.settings_grid_view,
        groupRes = Res.string.settings_group_layout
    ),
    GRID_COLUMNS(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.ViewColumn,
        Res.string.settings_grid_columns,
        groupRes = Res.string.settings_group_layout,
        visible = { it.preferences.viewMode == ViewMode.GRID }
    ),
    GALLERY_GRID_VIEW(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.ViewModule,
        Res.string.settings_gallery_grid_view,
        groupRes = Res.string.settings_group_layout
    ),
    GALLERY_GRID_COLUMNS(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.ViewComfy,
        Res.string.settings_gallery_grid_columns,
        groupRes = Res.string.settings_group_layout,
        visible = { it.preferences.galleryViewMode == ViewMode.GRID }
    ),
    COMPACT_LAYOUT(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.UnfoldLess,
        Res.string.settings_compact_layout,
        Res.string.settings_tighter_list_rows_without,
        Res.string.settings_group_layout,
        { it.preferences.viewMode == ViewMode.LIST || it.preferences.galleryViewMode == ViewMode.LIST }
    ),
    FULL_NAMES(
        SettingsSectionType.APPEARANCE,
        Icons.AutoMirrored.Filled.WrapText,
        Res.string.settings_full_names,
        Res.string.settings_full_names_subtitle,
        Res.string.settings_group_layout
    ),
    FOLDER_SIZE_BELOW(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.SdStorage,
        Res.string.settings_folder_size_below,
        Res.string.settings_folder_size_below_subtitle,
        Res.string.settings_group_layout
    ),
    LINK_PREVIEWS(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.Link,
        Res.string.settings_link_previews,
        Res.string.settings_link_previews_subtitle,
        Res.string.settings_group_content
    ),
    RECENT_FILES(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.History,
        Res.string.settings_recent_files,
        Res.string.settings_recent_files_subtitle,
        Res.string.settings_group_content
    ),
    HIDDEN_SHORTCUT(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.VisibilityOff,
        Res.string.settings_hidden_shortcut,
        Res.string.settings_shows_hidden_collection_home,
        Res.string.settings_group_content
    ),
    ARCHIVED_SHORTCUT(
        SettingsSectionType.APPEARANCE,
        Icons.Filled.Archive,
        Res.string.settings_archived_shortcut,
        Res.string.settings_shows_archived_collection_home,
        Res.string.settings_group_content
    ),

    STREAM_BEFORE_DOWNLOAD(
        SettingsSectionType.PLAYBACK,
        Icons.Filled.Downloading,
        Res.string.settings_stream_downloading,
        Res.string.settings_play_videos_load_instead
    ),
    BACKGROUND_PLAYBACK(
        SettingsSectionType.PLAYBACK,
        Icons.Filled.Headphones,
        Res.string.settings_background_playback,
        visible = { it.capabilities.supportsBackgroundPlayback }
    ),
    RESUME_PLAYBACK(
        SettingsSectionType.PLAYBACK,
        Icons.Filled.History,
        Res.string.settings_resume_playback,
        Res.string.settings_resume_playback_summary
    ),

    NOTIFICATION_PERMISSION(
        SettingsSectionType.NOTIFICATIONS,
        AppPermission.NOTIFICATIONS.icon(),
        Res.string.permission_notifications_title,
        visible = { !it.notificationsGranted && AppPermission.NOTIFICATIONS in it.requestablePermissions }
    ),
    BACKUP_NOTIFICATIONS(
        SettingsSectionType.NOTIFICATIONS,
        Icons.Filled.Notifications,
        Res.string.settings_backup_results
    ),
    FAILURE_NOTIFICATIONS(
        SettingsSectionType.NOTIFICATIONS,
        Icons.Filled.ErrorOutline,
        Res.string.settings_failures
    ),

    APP_LOCK(
        SettingsSectionType.SECURITY,
        Icons.Filled.Lock,
        Res.string.settings_app_lock,
        Res.string.settings_require_fingerprint_screen_lock,
        Res.string.settings_group_privacy,
        { it.capabilities.supportsAppLock }
    ),
    AUTO_LOCK(
        SettingsSectionType.SECURITY,
        Icons.Filled.LockClock,
        Res.string.settings_auto_lock,
        groupRes = Res.string.settings_group_privacy,
        visible = { it.capabilities.supportsAppLock && it.preferences.appLockEnabled }
    ),
    HIDDEN_LOCK(
        SettingsSectionType.SECURITY,
        Icons.Filled.VisibilityOff,
        Res.string.settings_hidden_lock,
        Res.string.settings_hidden_lock_subtitle,
        Res.string.settings_group_privacy,
        { it.capabilities.supportsAppLock }
    ),
    BLOCK_SCREENSHOTS(
        SettingsSectionType.SECURITY,
        Icons.Filled.NoPhotography,
        Res.string.settings_block_screenshots,
        Res.string.settings_hides_app_screenshots_screen,
        Res.string.settings_group_privacy,
        { it.capabilities.supportsScreenCaptureBlocking }
    ),
    ENCRYPT_THUMBNAILS(
        SettingsSectionType.SECURITY,
        Icons.Filled.Image,
        Res.string.settings_encrypt_thumbnails,
        Res.string.settings_protects_cached_previews_device,
        Res.string.settings_group_privacy
    ),
    ENCRYPT_UPLOADS(
        SettingsSectionType.SECURITY,
        Icons.Filled.EnhancedEncryption,
        Res.string.settings_encrypt_uploads,
        Res.string.settings_files_sealed_leaving_device,
        Res.string.settings_group_encryption,
        { it.currentDrive?.owned == true }
    ),
    CHANGE_PASSPHRASE(
        SettingsSectionType.SECURITY,
        Icons.Filled.Password,
        Res.string.settings_change_passphrase,
        groupRes = Res.string.settings_group_encryption,
        visible = {
            val drive = it.currentDrive
            drive != null && drive.owned && (drive.encryptUploads || drive.ownKey) && drive.keyReady
        }
    ),
    SET_PASSPHRASE(
        SettingsSectionType.SECURITY,
        Icons.Filled.Password,
        Res.string.settings_set_passphrase,
        groupRes = Res.string.settings_group_encryption,
        visible = {
            val drive = it.currentDrive
            drive != null && drive.owned && (drive.encryptUploads || drive.ownKey) && !drive.keyReady
        }
    ),
    RESTORE_ENCRYPTION_KEY(
        SettingsSectionType.SECURITY,
        Icons.Filled.SettingsBackupRestore,
        Res.string.settings_restore_encryption_key,
        groupRes = Res.string.settings_group_encryption,
        visible = { it.currentDrive != null }
    ),

    PERMISSION_PHOTOS(
        SettingsSectionType.PERMISSIONS,
        AppPermission.MEDIA_IMAGES.icon(),
        Res.string.permission_photos_title,
        visible = { AppPermission.MEDIA_IMAGES in it.requestablePermissions }
    ),
    PERMISSION_VIDEOS(
        SettingsSectionType.PERMISSIONS,
        AppPermission.MEDIA_VIDEO.icon(),
        Res.string.permission_videos_title,
        visible = { AppPermission.MEDIA_VIDEO in it.requestablePermissions }
    ),
    PERMISSION_NOTIFICATIONS(
        SettingsSectionType.PERMISSIONS,
        AppPermission.NOTIFICATIONS.icon(),
        Res.string.permission_notifications_title,
        visible = { AppPermission.NOTIFICATIONS in it.requestablePermissions }
    ),
    PERMISSION_ALL_FILES(
        SettingsSectionType.PERMISSIONS,
        AppPermission.ALL_FILES.icon(),
        Res.string.permission_all_files_title,
        visible = { AppPermission.ALL_FILES in it.requestablePermissions }
    ),
    PERMISSION_BATTERY(
        SettingsSectionType.PERMISSIONS,
        AppPermission.UNRESTRICTED_BATTERY.icon(),
        Res.string.permission_battery_title,
        visible = { AppPermission.UNRESTRICTED_BATTERY in it.requestablePermissions }
    ),

    PROXY(
        SettingsSectionType.ADVANCED,
        Icons.Filled.Dns,
        Res.string.settings_proxy,
        Res.string.settings_proxy_subtitle,
        Res.string.settings_group_network
    ),
    TRANSFERS_WIFI_ONLY(
        SettingsSectionType.ADVANCED,
        Icons.Filled.NetworkWifi,
        Res.string.settings_transfers_wi_fi_only,
        Res.string.settings_transfers_wi_fi_only_summary,
        Res.string.settings_group_network,
        { it.capabilities.detectsMeteredNetworks }
    ),
    PARALLEL_TRANSFERS(
        SettingsSectionType.ADVANCED,
        Icons.Filled.SwapVert,
        Res.string.settings_parallel_transfers,
        groupRes = Res.string.settings_group_transfers
    ),
    RETRY_ATTEMPTS(
        SettingsSectionType.ADVANCED,
        Icons.Filled.Replay,
        Res.string.settings_retry_attempts,
        groupRes = Res.string.settings_group_transfers
    ),
    DEBUG_LOGGING(
        SettingsSectionType.ADVANCED,
        Icons.Filled.BugReport,
        Res.string.settings_debug_logging,
        groupRes = Res.string.settings_group_debugging
    ),
    SHOW_DEBUG_LOG(
        SettingsSectionType.ADVANCED,
        Icons.Filled.FolderOpen,
        Res.string.settings_show_debug_log,
        Res.string.settings_show_debug_log_subtitle,
        Res.string.settings_group_debugging,
        { it.preferences.debugLogging && it.revealsDebugLog }
    ),
    SHARE_DEBUG_LOG(
        SettingsSectionType.ADVANCED,
        Icons.Filled.Share,
        Res.string.settings_share_debug_log,
        Res.string.settings_share_debug_log_subtitle,
        Res.string.settings_group_debugging,
        { it.preferences.debugLogging && !it.revealsDebugLog }
    ),

    CHECK_UPDATES(
        SettingsSectionType.ABOUT,
        Icons.Filled.Update,
        Res.string.about_check_updates,
        Res.string.about_check_updates_summary,
        Res.string.about_section_updates
    ),
    AUTO_CHECK_UPDATES(
        SettingsSectionType.ABOUT,
        Icons.Filled.Autorenew,
        Res.string.about_auto_check,
        Res.string.about_auto_check_summary,
        Res.string.about_section_updates
    ),
    SOURCE_CODE(
        SettingsSectionType.ABOUT,
        Icons.Filled.Code,
        Res.string.about_source_code,
        Res.string.about_source_code_summary,
        Res.string.about_section_project
    ),
    TELEGRAM(
        SettingsSectionType.ABOUT,
        Icons.AutoMirrored.Filled.Send,
        Res.string.about_telegram,
        Res.string.about_telegram_summary,
        Res.string.about_section_project
    ),
    DONATE(
        SettingsSectionType.ABOUT,
        Icons.Filled.Coffee,
        Res.string.about_donate,
        Res.string.about_donate_summary,
        Res.string.about_section_project
    )
}

internal fun hiddenSettingsSections(
    capabilities: PlatformCapabilities,
    canEdit: Boolean
): Set<SettingsSectionType> = buildSet {
    if (!capabilities.supportsAutoBackup || !canEdit) add(SettingsSectionType.BACKUP)
    if (!capabilities.requiresPermissions) add(SettingsSectionType.PERMISSIONS)
    if (!capabilities.supportsNotificationSettings) add(SettingsSectionType.NOTIFICATIONS)
}
