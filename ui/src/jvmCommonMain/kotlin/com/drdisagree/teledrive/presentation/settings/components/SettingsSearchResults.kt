package com.drdisagree.teledrive.presentation.settings.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.core.permissions.AppPermission
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.LocalCanEdit
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.liquidGlassSupported
import com.drdisagree.teledrive.presentation.files.components.CrumbSeparator
import com.drdisagree.teledrive.presentation.navigation.LocalBottomBarInset
import com.drdisagree.teledrive.presentation.platform.LocalDownloadLocationConfigurable
import com.drdisagree.teledrive.presentation.platform.LocalFileRevealer
import com.drdisagree.teledrive.presentation.platform.LocalLauncherIconOptions
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.settings.SettingsClickRow
import com.drdisagree.teledrive.presentation.settings.SettingsGroup
import com.drdisagree.teledrive.presentation.settings.SettingsSearchContext
import com.drdisagree.teledrive.presentation.settings.SettingsSearchEntry
import com.drdisagree.teledrive.presentation.settings.SettingsSearchMatches
import com.drdisagree.teledrive.presentation.settings.SettingsSectionType
import com.drdisagree.teledrive.presentation.settings.SettingsViewModel
import com.drdisagree.teledrive.presentation.settings.filterSettings
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_no_results
import com.drdisagree.teledrive.resources.app_nothing_matches_search
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SettingsSearchResults(
    query: String,
    scrollState: ScrollState,
    padding: PaddingValues,
    onSelectSection: (SettingsSectionType) -> Unit,
    onSelectEntry: (SettingsSearchEntry) -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentDrive by viewModel.currentDrive.collectAsStateWithLifecycle()
    val driveLoaded by viewModel.driveLoaded.collectAsStateWithLifecycle()
    val capabilities = LocalPlatformCapabilities.current
    val permissionChecker = viewModel.permissionChecker

    val context = SettingsSearchContext(
        preferences = state.preferences,
        capabilities = capabilities,
        canEdit = LocalCanEdit.current,
        currentDrive = currentDrive,
        downloadLocationConfigurable = LocalDownloadLocationConfigurable.current,
        revealsDebugLog = LocalFileRevealer.current != null,
        hasLauncherIconOptions = LocalLauncherIconOptions.current != null,
        liquidGlassSupported = liquidGlassSupported,
        requestablePermissions = AppPermission.entries.filter(permissionChecker::isRequestable).toSet(),
        notificationsGranted = permissionChecker.isGranted(AppPermission.NOTIFICATIONS)
    )

    SettingsSearchResultsContent(
        query = query,
        scrollState = scrollState,
        context = context,
        loading = state.loading || !driveLoaded,
        padding = padding,
        onSelectSection = onSelectSection,
        onSelectEntry = onSelectEntry
    )
}

@Composable
internal fun SettingsSearchResultsContent(
    query: String,
    scrollState: ScrollState,
    context: SettingsSearchContext,
    loading: Boolean,
    padding: PaddingValues,
    onSelectSection: (SettingsSectionType) -> Unit,
    onSelectEntry: (SettingsSearchEntry) -> Unit
) {
    if (loading) return

    val resolved = buildMap<StringResource, String> {
        SettingsSectionType.entries.forEach { put(it.titleRes, stringResource(it.titleRes)) }
        SettingsSearchEntry.entries.forEach { entry ->
            put(entry.titleRes, stringResource(entry.titleRes))
            entry.summaryRes?.let { put(it, stringResource(it)) }
            entry.groupRes?.let { put(it, stringResource(it)) }
        }
    }

    val results = filterSettings(query, context) { res -> resolved[res].orEmpty() }
    val bottomInset = padding.calculateBottomPadding() + LocalBottomBarInset.current

    if (results.isEmpty) {
        EmptyState(
            icon = Icons.Outlined.Search,
            title = stringResource(Res.string.app_no_results),
            description = stringResource(Res.string.app_nothing_matches_search),
            modifier = Modifier.padding(
                top = padding.calculateTopPadding(),
                bottom = bottomInset
            )
        )
        return
    }

    SettingsSearchResultsList(
        query = query,
        results = results,
        resolved = resolved,
        scrollState = scrollState,
        padding = padding,
        bottomInset = bottomInset,
        onSelectSection = onSelectSection,
        onSelectEntry = onSelectEntry
    )
}

@Composable
private fun SettingsSearchResultsList(
    query: String,
    results: SettingsSearchMatches,
    resolved: Map<StringResource, String>,
    scrollState: ScrollState,
    padding: PaddingValues,
    bottomInset: Dp,
    onSelectSection: (SettingsSectionType) -> Unit,
    onSelectEntry: (SettingsSearchEntry) -> Unit
) {
    Box {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Spacer(Modifier.height(padding.calculateTopPadding() + 8.dp))

            if (results.sections.isNotEmpty()) {
                SettingsGroup {
                    results.sections.forEach { section ->
                        add {
                            SectionRow(
                                section = section,
                                onClick = { onSelectSection(section) },
                                match = query
                            )
                        }
                    }
                }
            }

            if (results.sections.isNotEmpty() && results.entries.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
            }

            if (results.entries.isNotEmpty()) {
                SettingsGroup {
                    results.entries.forEach { entry ->
                        add {
                            SettingsClickRow(
                                title = resolved[entry.titleRes].orEmpty(),
                                subtitleContent = {
                                    BreadcrumbSubtitle(
                                        sectionName = resolved[entry.section.titleRes].orEmpty(),
                                        groupName = entry.groupRes?.let { resolved[it] }
                                    )
                                },
                                icon = entry.section.icon,
                                onClick = { onSelectEntry(entry) },
                                match = query
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp + bottomInset))
        }

        VerticalScrollbar(
            scrollState,
            PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding()
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreadcrumbSubtitle(sectionName: String, groupName: String?) {
    FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
        Text(
            text = sectionName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (groupName != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CrumbSeparator()
                Text(
                    text = groupName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
