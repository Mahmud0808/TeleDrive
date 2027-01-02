package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.AppBackHandler
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LocalCanEdit
import com.drdisagree.teledrive.presentation.components.ToolbarSearchField
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.navigation.LocalBottomBarInset
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.settings.components.SectionRow
import com.drdisagree.teledrive.presentation.settings.components.SettingsSearchResults
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.files_search
import com.drdisagree.teledrive.resources.settings
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: (() -> Unit)?,
    onOpenSection: (SettingsSectionType, String?) -> Unit,
    searchContent: @Composable (
        query: String,
        scrollState: ScrollState,
        padding: PaddingValues,
        onSelectSection: (SettingsSectionType) -> Unit,
        onSelectEntry: (SettingsSearchEntry) -> Unit
    ) -> Unit = { query, scrollState, padding, onSelectSection, onSelectEntry ->
        SettingsSearchResults(
            query = query,
            scrollState = scrollState,
            padding = padding,
            onSelectSection = onSelectSection,
            onSelectEntry = onSelectEntry
        )
    }
) {
    val focusManager = LocalFocusManager.current
    val searchFocus = remember { FocusRequester() }

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var shouldFocusSearch by rememberSaveable { mutableStateOf(false) }

    val showingResults = searchOpen && query.isNotBlank()
    val scrollState = rememberScrollState()
    val resultsScrollState = rememberSaveable(searchOpen, saver = ScrollState.Saver) { ScrollState(0) }
    val lifted by rememberToolbarLift(if (showingResults) resultsScrollState else scrollState)

    val closeSearch = {
        focusManager.clearFocus()
        searchOpen = false
        query = ""
        shouldFocusSearch = false
    }

    val openResult: (SettingsSectionType, String?) -> Unit = { section, target ->
        focusManager.clearFocus()
        shouldFocusSearch = false
        onOpenSection(section, target)
    }

    AppBackHandler(enabled = searchOpen, onBack = closeSearch)

    GlassScaffold(
        modifier = if (searchOpen) {
            Modifier.onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    closeSearch()
                    true
                } else {
                    false
                }
            }
        } else {
            Modifier
        },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    if (searchOpen) {
                        LaunchedEffect(shouldFocusSearch) {
                            if (shouldFocusSearch) {
                                searchFocus.requestFocus()
                                shouldFocusSearch = false
                            }
                        }

                        ToolbarSearchField(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = stringResource(Res.string.files_search),
                            modifier = Modifier.focusRequester(searchFocus)
                        )
                    } else {
                        GlassToolbarTitle { Text(stringResource(Res.string.settings)) }
                    }
                },
                navigationIcon = {
                    (if (searchOpen) closeSearch else onBack)?.let {
                        GlassToolbarItem {
                            IconTooltip(label = stringResource(Res.string.common_back)) {
                                IconButton(onClick = it) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(Res.string.common_back)
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    if (!searchOpen) {
                        GlassToolbarItem {
                            IconTooltip(label = stringResource(Res.string.files_search)) {
                                IconButton(
                                    onClick = {
                                        searchOpen = true
                                        shouldFocusSearch = true
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.Search,
                                        contentDescription = stringResource(Res.string.files_search)
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (showingResults) {
            searchContent(
                query,
                resultsScrollState,
                padding,
                { section -> openResult(section, null) },
                { entry -> openResult(entry.section, entry.name) }
            )
            return@GlassScaffold
        }

        Box {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Spacer(Modifier.height(padding.calculateTopPadding() + 8.dp))

                val hiddenSections = hiddenSettingsSections(
                    LocalPlatformCapabilities.current,
                    LocalCanEdit.current
                )

                SECTION_GROUPS
                    .map { group -> group.filterNot { it in hiddenSections } }
                    .filter { it.isNotEmpty() }
                    .forEachIndexed { index, group ->
                        if (index > 0) Spacer(Modifier.height(GROUP_GAP))
                        SettingsGroup {
                            group.forEach { section ->
                                add {
                                    SectionRow(
                                        section = section,
                                        onClick = { onOpenSection(section, null) }
                                    )
                                }
                            }
                        }
                    }

                Spacer(
                    Modifier.height(
                        24.dp + padding.calculateBottomPadding() + LocalBottomBarInset.current
                    )
                )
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
}

private val SECTION_GROUPS = listOf(
    listOf(SettingsSectionType.ACCOUNT, SettingsSectionType.BACKUP, SettingsSectionType.STORAGE),
    listOf(
        SettingsSectionType.APPEARANCE,
        SettingsSectionType.PLAYBACK,
        SettingsSectionType.NOTIFICATIONS
    ),
    listOf(
        SettingsSectionType.SECURITY,
        SettingsSectionType.PERMISSIONS,
        SettingsSectionType.ADVANCED
    ),
    listOf(SettingsSectionType.ABOUT)
)

private val GROUP_GAP = 16.dp
