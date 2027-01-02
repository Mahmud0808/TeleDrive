package com.drdisagree.teledrive.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewComfy
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.drdisagree.teledrive.domain.model.AppLanguage
import com.drdisagree.teledrive.domain.model.AppTheme
import com.drdisagree.teledrive.domain.model.LauncherIcon
import com.drdisagree.teledrive.domain.model.LayoutDensity
import com.drdisagree.teledrive.domain.model.ThemeColor
import com.drdisagree.teledrive.domain.model.ThemeStyle
import com.drdisagree.teledrive.domain.model.ViewMode
import com.drdisagree.teledrive.presentation.components.ChoiceDialog
import com.drdisagree.teledrive.presentation.components.glass.liquidGlassSupported
import com.drdisagree.teledrive.presentation.platform.LocalLauncherIconOptions
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.settings.LauncherIconPicker
import com.drdisagree.teledrive.presentation.settings.SettingsClickRow
import com.drdisagree.teledrive.presentation.settings.SettingsGroup
import com.drdisagree.teledrive.presentation.settings.SettingsSliderRow
import com.drdisagree.teledrive.presentation.settings.SettingsSwitchRow
import com.drdisagree.teledrive.presentation.settings.SettingsUiState
import com.drdisagree.teledrive.presentation.settings.SettingsViewModel
import com.drdisagree.teledrive.presentation.settings.ThemeColorPicker
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.language_labels
import com.drdisagree.teledrive.resources.launcher_icon_labels
import com.drdisagree.teledrive.resources.settings_app_icon
import com.drdisagree.teledrive.resources.settings_archived_shortcut
import com.drdisagree.teledrive.resources.settings_color_style
import com.drdisagree.teledrive.resources.settings_color_style_system
import com.drdisagree.teledrive.resources.settings_compact_layout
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
import com.drdisagree.teledrive.resources.settings_group_display
import com.drdisagree.teledrive.resources.settings_group_layout
import com.drdisagree.teledrive.resources.settings_hidden_shortcut
import com.drdisagree.teledrive.resources.settings_language
import com.drdisagree.teledrive.resources.settings_link_previews
import com.drdisagree.teledrive.resources.settings_link_previews_subtitle
import com.drdisagree.teledrive.resources.settings_liquid_glass
import com.drdisagree.teledrive.resources.settings_liquid_glass_battery_saver
import com.drdisagree.teledrive.resources.settings_liquid_glass_battery_saver_summary
import com.drdisagree.teledrive.resources.settings_liquid_glass_summary
import com.drdisagree.teledrive.resources.settings_pure_black
import com.drdisagree.teledrive.resources.settings_pure_black_summary
import com.drdisagree.teledrive.resources.settings_recent_files
import com.drdisagree.teledrive.resources.settings_recent_files_subtitle
import com.drdisagree.teledrive.resources.settings_shows_archived_collection_home
import com.drdisagree.teledrive.resources.settings_shows_hidden_collection_home
import com.drdisagree.teledrive.resources.settings_theme
import com.drdisagree.teledrive.resources.settings_tighter_list_rows_without
import com.drdisagree.teledrive.resources.theme_color_labels
import com.drdisagree.teledrive.resources.theme_dark
import com.drdisagree.teledrive.resources.theme_labels
import com.drdisagree.teledrive.resources.theme_light
import com.drdisagree.teledrive.resources.theme_style_labels
import com.drdisagree.teledrive.resources.theme_system
import java.text.Collator
import java.util.Locale
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppearanceSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val prefs = state.preferences
    val capabilities = LocalPlatformCapabilities.current

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val iconOptions = LocalLauncherIconOptions.current
    val iconLabels = LauncherIcon.entries.zip(stringArrayResource(Res.array.launcher_icon_labels)).toMap()

    var showStyleDialog by remember { mutableStateOf(false) }

    val colorLabels = ThemeColor.entries.zip(stringArrayResource(Res.array.theme_color_labels)).toMap()
    val styleLabels = ThemeStyle.entries.zip(stringArrayResource(Res.array.theme_style_labels))

    val languageLabels = stringArrayResource(Res.array.language_labels)
    val languageOptions = remember(languageLabels) {
        val collator = Collator.getInstance(Locale.ROOT)
        val options = AppLanguage.entries.zip(languageLabels)

        options.take(1) + options.drop(1).sortedWith(compareBy(collator) { it.second })
    }

    val themeColors = ThemeColor.entries.filter { it != ThemeColor.AUTO || capabilities.supportsDynamicColor }
    val themeColor = prefs.themeColor?.takeIf { it in themeColors }
        ?: if (capabilities.supportsDynamicColor) ThemeColor.AUTO else ThemeColor.BLUE

    if (showThemeDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_theme),
            options = AppTheme.entries.zip(stringArrayResource(Res.array.theme_labels)),
            selected = prefs.theme,
            onSelect = { choice ->
                showThemeDialog = false
                viewModel.update { it.copy(theme = choice) }
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_language),
            options = languageOptions,
            selected = prefs.language,
            onSelect = { choice ->
                showLanguageDialog = false
                viewModel.update { it.copy(language = choice) }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showStyleDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_color_style),
            options = styleLabels,
            selected = prefs.themeStyle,
            onSelect = { choice ->
                showStyleDialog = false
                viewModel.update { it.copy(themeStyle = choice) }
            },
            onDismiss = { showStyleDialog = false }
        )
    }

    SettingsGroup {
        add {
            SettingsClickRow(
                icon = Icons.Filled.Language,
                title = stringResource(Res.string.settings_language),
                subtitle = languageLabels.getOrNull(prefs.language.ordinal).orEmpty(),
                onClick = { showLanguageDialog = true }
            )
        }
    }

    if (iconOptions != null) {
        SettingsGroup(stringResource(Res.string.settings_app_icon)) {
            add {
                LauncherIconPicker(
                    options = iconOptions,
                    labels = iconLabels,
                    selected = prefs.launcherIcon,
                    onSelect = { choice -> viewModel.update { it.copy(launcherIcon = choice) } }
                )
            }
        }
    }

    SettingsGroup(stringResource(Res.string.settings_group_colors)) {
        add {
            ThemeColorPicker(
                colors = themeColors,
                labels = colorLabels,
                selected = themeColor,
                style = if (themeColor == ThemeColor.AUTO) ThemeStyle.VIBRANT else prefs.themeStyle,
                onSelect = { choice -> viewModel.update { it.copy(themeColor = choice) } }
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.Palette,
                title = stringResource(Res.string.settings_color_style),
                subtitle = if (themeColor == ThemeColor.AUTO) {
                    stringResource(Res.string.settings_color_style_system)
                } else {
                    styleLabels.first { it.first == prefs.themeStyle }.second
                },
                enabled = themeColor != ThemeColor.AUTO,
                onClick = { showStyleDialog = true }
            )
        }
    }

    SettingsGroup(stringResource(Res.string.settings_group_display)) {
        add {
            SettingsClickRow(
                icon = Icons.Filled.Brightness6,
                title = stringResource(Res.string.settings_theme),
                subtitle = when (prefs.theme) {
                    AppTheme.LIGHT -> stringResource(Res.string.theme_light)
                    AppTheme.DARK -> stringResource(Res.string.theme_dark)
                    AppTheme.SYSTEM -> stringResource(Res.string.theme_system)
                },
                onClick = { showThemeDialog = true }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.Contrast,
                title = stringResource(Res.string.settings_pure_black),
                subtitle = stringResource(Res.string.settings_pure_black_summary),
                checked = prefs.pureBlack,
                enabled = prefs.theme != AppTheme.LIGHT,
                onChange = { value -> viewModel.update { it.copy(pureBlack = value) } }
            )
        }

        add(visible = liquidGlassSupported) {
            SettingsSwitchRow(
                icon = Icons.Filled.BlurOn,
                title = stringResource(Res.string.settings_liquid_glass),
                subtitle = stringResource(Res.string.settings_liquid_glass_summary),
                checked = prefs.liquidGlass,
                onChange = { value -> viewModel.update { it.copy(liquidGlass = value) } }
            )
        }

        add(visible = liquidGlassSupported && prefs.liquidGlass) {
            SettingsSwitchRow(
                icon = Icons.Filled.BatterySaver,
                title = stringResource(Res.string.settings_liquid_glass_battery_saver),
                subtitle = stringResource(Res.string.settings_liquid_glass_battery_saver_summary),
                checked = prefs.liquidGlassBatterySaver,
                onChange = { value ->
                    viewModel.update { it.copy(liquidGlassBatterySaver = value) }
                }
            )
        }
    }

    SettingsGroup(stringResource(Res.string.settings_group_layout)) {
        add {
            SettingsSwitchRow(
                icon = Icons.Filled.GridView,
                title = stringResource(Res.string.settings_grid_view),
                checked = prefs.viewMode == ViewMode.GRID,
                onChange = { value ->
                    viewModel.update {
                        it.copy(viewMode = if (value) ViewMode.GRID else ViewMode.LIST)
                    }
                }
            )
        }

        add(visible = prefs.viewMode == ViewMode.GRID) {
            SettingsSliderRow(
                icon = Icons.Filled.ViewColumn,
                title = stringResource(Res.string.settings_grid_columns),
                value = prefs.gridSize,
                range = 2..6,
                onChange = { value -> viewModel.update { it.copy(gridSize = value) } }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.ViewModule,
                title = stringResource(Res.string.settings_gallery_grid_view),
                checked = prefs.galleryViewMode == ViewMode.GRID,
                onChange = { value ->
                    viewModel.update {
                        it.copy(galleryViewMode = if (value) ViewMode.GRID else ViewMode.LIST)
                    }
                }
            )
        }

        add(visible = prefs.galleryViewMode == ViewMode.GRID) {
            SettingsSliderRow(
                icon = Icons.Filled.ViewComfy,
                title = stringResource(Res.string.settings_gallery_grid_columns),
                value = prefs.galleryGridSize,
                range = 2..6,
                onChange = { value -> viewModel.update { it.copy(galleryGridSize = value) } }
            )
        }

        add(visible = prefs.viewMode == ViewMode.LIST || prefs.galleryViewMode == ViewMode.LIST) {
            SettingsSwitchRow(
                icon = Icons.Filled.UnfoldLess,
                title = stringResource(Res.string.settings_compact_layout),
                subtitle = stringResource(Res.string.settings_tighter_list_rows_without),
                checked = prefs.layoutDensity == LayoutDensity.COMPACT,
                onChange = { value ->
                    viewModel.update {
                        it.copy(
                            layoutDensity = if (value) LayoutDensity.COMPACT
                            else LayoutDensity.COMFORTABLE
                        )
                    }
                }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.AutoMirrored.Filled.WrapText,
                title = stringResource(Res.string.settings_full_names),
                subtitle = stringResource(Res.string.settings_full_names_subtitle),
                checked = prefs.showFullNames,
                onChange = { value -> viewModel.update { it.copy(showFullNames = value) } }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.SdStorage,
                title = stringResource(Res.string.settings_folder_size_below),
                subtitle = stringResource(Res.string.settings_folder_size_below_subtitle),
                checked = prefs.folderSizeBelowCount,
                onChange = { value -> viewModel.update { it.copy(folderSizeBelowCount = value) } }
            )
        }
    }

    SettingsGroup(stringResource(Res.string.settings_group_content)) {
        add {
            SettingsSwitchRow(
                icon = Icons.Filled.Link,
                title = stringResource(Res.string.settings_link_previews),
                subtitle = stringResource(Res.string.settings_link_previews_subtitle),
                checked = prefs.linkPreviews,
                onChange = { value -> viewModel.update { it.copy(linkPreviews = value) } }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.History,
                title = stringResource(Res.string.settings_recent_files),
                subtitle = stringResource(Res.string.settings_recent_files_subtitle),
                checked = prefs.showRecentFiles,
                onChange = { value -> viewModel.update { it.copy(showRecentFiles = value) } }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.VisibilityOff,
                title = stringResource(Res.string.settings_hidden_shortcut),
                subtitle = stringResource(Res.string.settings_shows_hidden_collection_home),
                checked = prefs.showHiddenFiles,
                onChange = { value -> viewModel.update { it.copy(showHiddenFiles = value) } }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.Archive,
                title = stringResource(Res.string.settings_archived_shortcut),
                subtitle = stringResource(Res.string.settings_shows_archived_collection_home),
                checked = prefs.showArchivedFiles,
                onChange = { value ->
                    viewModel.update { it.copy(showArchivedFiles = value) }
                }
            )
        }
    }
}
