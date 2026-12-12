package com.drdisagree.teledrive.presentation.search

import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.common.AppBackHandler
import com.drdisagree.teledrive.presentation.components.ActionMenu
import com.drdisagree.teledrive.presentation.components.CollectionShortcuts
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.FileInfoSheet
import com.drdisagree.teledrive.presentation.components.FileListItem
import com.drdisagree.teledrive.presentation.components.FolderRow
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.LazyIndexLocator
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.PointerMenu
import com.drdisagree.teledrive.presentation.components.RenameDialog
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.keyboardCollection
import com.drdisagree.teledrive.presentation.components.keyboardCollectionItem
import com.drdisagree.teledrive.presentation.components.label
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.pointerBackground
import com.drdisagree.teledrive.presentation.components.rememberKeyboardCollection
import com.drdisagree.teledrive.presentation.components.rememberPointerItems
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.components.skeleton.CollectionSkeleton
import com.drdisagree.teledrive.presentation.files.FolderPickerHost
import com.drdisagree.teledrive.presentation.platform.LocalFileSharer
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.preview.PreviewSequence
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_backed_up
import com.drdisagree.teledrive.resources.app_no_results
import com.drdisagree.teledrive.resources.app_not_backed_up
import com.drdisagree.teledrive.resources.app_nothing_matches_search
import com.drdisagree.teledrive.resources.app_search_drive
import com.drdisagree.teledrive.resources.app_search_files
import com.drdisagree.teledrive.resources.app_search_name_filter_type
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_add_favorites
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_clear
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.common_make_available_offline
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_organize
import com.drdisagree.teledrive.resources.common_remove_from_offline
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_select_all
import com.drdisagree.teledrive.resources.common_share
import com.drdisagree.teledrive.resources.common_storage_actions
import com.drdisagree.teledrive.resources.files_archive
import com.drdisagree.teledrive.resources.files_copy
import com.drdisagree.teledrive.resources.files_copy_here
import com.drdisagree.teledrive.resources.files_copy_to
import com.drdisagree.teledrive.resources.files_hide
import com.drdisagree.teledrive.resources.files_move
import com.drdisagree.teledrive.resources.files_move_here
import com.drdisagree.teledrive.resources.files_move_to
import com.drdisagree.teledrive.resources.files_rename_file
import com.drdisagree.teledrive.resources.info_details
import com.drdisagree.teledrive.resources.preview_remove_favorites
import com.drdisagree.teledrive.resources.preview_share_chooser_title
import com.drdisagree.teledrive.resources.preview_unarchive
import com.drdisagree.teledrive.resources.search_open_folder
import com.drdisagree.teledrive.resources.search_section_files
import com.drdisagree.teledrive.resources.search_section_folders
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenFile: (String, PreviewSequence) -> Unit,
    onOpenFolder: (String, String?) -> Unit,
    viewModel: SearchViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)
    var showSelectionMenu by remember { mutableStateOf(false) }
    var showMovePicker by remember { mutableStateOf(false) }
    var showCopyPicker by remember { mutableStateOf(false) }

    AppBackHandler(enabled = state.selectionMode) { viewModel.clearSelection() }

    val folderStart = if (state.folders.isNotEmpty()) 1 else 0
    val fileStart = if (state.folders.isNotEmpty()) {
        folderStart + state.folders.size + if (state.results.isNotEmpty()) 1 else 0
    } else {
        0
    }
    val fileIdAt: (Int) -> String? = { index -> state.results.getOrNull(index - fileStart)?.id }
    val keyboard = rememberKeyboardCollection(listState) { index ->
        index >= fileStart || index in folderStart until folderStart + state.folders.size
    }
    val pointerActions = if (state.selectionMode) {
        searchSelectionActions(
            state = state,
            viewModel = viewModel,
            onOpenFolder = onOpenFolder,
            onMove = { showMovePicker = true },
            onCopy = { showCopyPicker = true },
            includeMove = true
        )
    } else {
        emptyList()
    }
    val selectionActions = if (state.selectionMode) {
        searchSelectionActions(
            state = state,
            viewModel = viewModel,
            onOpenFolder = onOpenFolder,
            onMove = { showMovePicker = true },
            onCopy = { showCopyPicker = true },
            includeMove = false
        )
    } else {
        emptyList()
    }
    val pointer = LocalPlatformCapabilities.current.usesPointerSelection
    val clickSelected by viewModel.clickSelection.collectAsStateWithLifecycle()
    val plainClick = pointer && clickSelected
    var contextMenuAt by remember { mutableStateOf<Offset?>(null) }
    var screenOrigin by remember { mutableStateOf(Offset.Zero) }
    var contextCreatedSelection by remember { mutableStateOf(false) }
    val resultIdAt: (Int) -> String? = { index -> state.results.getOrNull(index)?.id }
    val openResult: (Int) -> Unit = { index ->
        state.results.getOrNull(index)?.let { file ->
            onOpenFile(
                file.id,
                PreviewSequence(
                    nameQuery = state.query.takeIf { it.isNotBlank() },
                    categories = state.filters.category
                        ?.let { category -> listOf(category) }
                        .orEmpty(),
                    sortField = state.filters.sortField,
                    sortDirection = state.filters.sortDirection
                )
            )
        }
    }
    val locator = remember { LazyIndexLocator() }
    val clickSelection by viewModel.clickSelection.collectAsStateWithLifecycle()
    val pointerItems = rememberPointerItems(
        resetKey = state.query,
        selectionActive = state.selectionMode,
        itemCount = state.results.size,
        clickSelection = clickSelection,
        isSelected = { index -> resultIdAt(index) in state.selection },
        selectOnly = { index, byClick ->
            resultIdAt(index)?.let { viewModel.selectOnly(it, byClick) }
        },
        toggle = { index -> resultIdAt(index)?.let(viewModel::toggleSelection) },
        selectRange = { range -> viewModel.selectRange(range.mapNotNull(resultIdAt)) },
        open = openResult,
        isSelectable = { resultIdAt(it) != null },
        indexAt = { at -> locator.indexAt(listState, at)?.let { it - fileStart } },
        onContextMenu = { at, created ->
            contextMenuAt = at
            contextCreatedSelection = created
        }
    )
    val pointerItem = pointerItems.item
    val ticks = !pointerItems.clickSelection
    val shortcuts = CollectionShortcuts(
        onToggleSelect = { index -> fileIdAt(index)?.let(viewModel::toggleSelection) },
        onSelectAll = viewModel::selectAll,
        onDelete = { index ->
            if (!state.selectionMode) fileIdAt(index)?.let(viewModel::toggleSelection)
            viewModel.trashSelected()
        },
        onBack = onBack,
        onClear = if (state.selectionMode) viewModel::clearSelection else null
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { screenOrigin = it.positionInRoot() }
    ) {
        PointerMenu(
            at = contextMenuAt?.minus(screenOrigin),
            actions = pointerActions,
            onDismiss = { acted ->
                contextMenuAt = null
                if (!acted && contextCreatedSelection) viewModel.clearSelection()
            }
        )
        GlassScaffold(
            topBar = {
                Column {
                if (state.selectionMode && !plainClick) {
                    SearchSelectionBar(
                        state = state,
                        lifted = lifted,
                        menuExpanded = showSelectionMenu,
                        onMenuExpandedChange = { showSelectionMenu = it },
                        viewModel = viewModel,
                        actions = selectionActions,
                        onMove = { showMovePicker = true }
                    )
                } else {
                    TopAppBar(
                        colors = liftedTopAppBarColors(lifted),
                        title = {
                            val glass = LocalGlassBackdrop.current != null
                            GlassToolbarItem(contentPadding = PaddingValues(horizontal = 4.dp)) {
                                OutlinedTextField(
                                    value = state.query,
                                    onValueChange = viewModel::setQuery,
                                    placeholder = { Text(stringResource(Res.string.app_search_files)) },
                                    singleLine = true,
                                    colors = if (glass) {
                                        OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent
                                        )
                                    } else {
                                        OutlinedTextFieldDefaults.colors()
                                    },
                                    modifier = Modifier.fillMaxWidth().dpadExit(),
                                    trailingIcon = {
                                        if (state.query.isNotEmpty()) {
                                            IconButton(onClick = { viewModel.setQuery("") }) {
                                                Icon(
                                                    Icons.Filled.Close,
                                                    contentDescription = stringResource(Res.string.common_clear)
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        },
                        navigationIcon = {
                            GlassToolbarItem {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(Res.string.common_back)
                                    )
                                }
                            }
                        }
                    )
                }
                    SearchFilters(state = state, viewModel = viewModel)
                }
            }
        ) { padding ->
            val topPadding = padding.calculateTopPadding()
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.searching -> CollectionSkeleton(
                        columns = 1,
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 12.dp + topPadding,
                            bottom = 12.dp + padding.calculateBottomPadding()
                        )
                    )
                    !state.searched -> EmptyState(
                        icon = Icons.Outlined.Search,
                        title = stringResource(Res.string.app_search_drive),
                        description = stringResource(Res.string.app_search_name_filter_type),
                        modifier = Modifier.padding(top = topPadding)
                    )

                    state.results.isEmpty() && state.folders.isEmpty() -> EmptyState(
                        icon = Icons.Outlined.Search,
                        title = stringResource(Res.string.app_no_results),
                        description = stringResource(Res.string.app_nothing_matches_search),
                        modifier = Modifier.padding(top = topPadding)
                    )

                    else -> Box {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .keyboardCollection(
                                    keyboard,
                                    state.folders.size + state.results.size,
                                    shortcuts
                                )
                                .then(locator.modifier)
                            .pointerBackground(
                                    enabled = pointer,
                                    onClick = viewModel::clearSelection,
                                    onContextMenu = {},
                                    onBack = onBack
                                ),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 12.dp + topPadding,
                                bottom = 12.dp + padding.calculateBottomPadding()
                            )
                        ) {
                            if (state.folders.isNotEmpty()) {
                                item(key = "folders_header") {
                                    SearchSectionHeader(
                                        title = stringResource(Res.string.search_section_folders),
                                        modifier = Modifier.animateItem()
                                    )
                                }
                                itemsIndexed(state.folders, key = { _, it -> "folder_${it.id}" }) { index, folder ->
                                    FolderRow(
                                        folder = folder,
                                        onClick = { onOpenFolder(folder.id, null) },
                                        modifier = Modifier
                                            .keyboardCollectionItem(keyboard, folderStart + index, index)
                                            .animateItem()
                                    )
                                }
                                if (state.results.isNotEmpty()) {
                                    item(key = "files_header") {
                                        SearchSectionHeader(
                                            title = stringResource(Res.string.search_section_files),
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }
                            itemsIndexed(state.results, key = { _, it -> it.id }) { index, file ->
                                FileListItem(
                                    file = file,
                                    selected = file.id in state.selection,
                                    checked = file.id in state.selection && ticks,
                                    selectionMode = state.selectionMode,
                                    onClick = {
                                        if (state.selectionMode && !pointer) {
                                            viewModel.toggleSelection(file.id)
                                        } else {
                                            onOpenFile(
                                                file.id,
                                                PreviewSequence(
                                                    nameQuery = state.query.takeIf { it.isNotBlank() },
                                                    categories = state.filters.category
                                                        ?.let { category -> listOf(category) }
                                                        .orEmpty(),
                                                    sortField = state.filters.sortField,
                                                    sortDirection = state.filters.sortDirection
                                                )
                                            )
                                        }
                                    },
                                    onLongClick = { viewModel.toggleSelection(file.id) },
                                    modifier = Modifier
                                        .then(pointerItem(index))
                                        .keyboardCollectionItem(
                                            keyboard,
                                            fileStart + index,
                                            state.folders.size + index
                                        )
                                        .animateItem()
                                )
                            }
                        }
                        VerticalScrollbar(listState, PaddingValues(top = topPadding, bottom = padding.calculateBottomPadding()))
                    }
                }
            }
        }
    }

    if (showMovePicker || showCopyPicker) {
        val moving = showMovePicker
        FolderPickerHost(
            title = stringResource(
                if (moving) Res.string.files_move_to else Res.string.files_copy_to
            ),
            confirmLabel = stringResource(
                if (moving) Res.string.files_move_here else Res.string.files_copy_here
            ),
            loadChildren = viewModel::childFolders,
            createFolder = viewModel::createFolderIn,
            onConfirm = { target ->
                showMovePicker = false
                showCopyPicker = false
                if (moving) viewModel.moveSelected(target) else viewModel.copySelected(target)
            },
            onDismiss = {
                showMovePicker = false
                showCopyPicker = false
            }
        )
    }

    val renameTarget by viewModel.renameTarget.collectAsStateWithLifecycle()
    renameTarget?.let { target ->
        RenameDialog(
            title = stringResource(Res.string.files_rename_file),
            initialValue = target.name,
            confirmLabel = stringResource(Res.string.common_rename),
            onConfirm = viewModel::confirmRename,
            onDismiss = viewModel::dismissRename
        )
    }

    val infoTarget by viewModel.infoTarget.collectAsStateWithLifecycle()
    infoTarget?.let { info ->
        FileInfoSheet(
            file = info.file,
            onDismiss = viewModel::dismissInfo,
            folderPath = info.folderPath,
            onOpenFolder = info.file.folderId
                ?.takeUnless { info.file.isArchived }
                ?.let { folderId -> { onOpenFolder(folderId, info.file.id) } }
        )
    }

    val fileSharer = LocalFileSharer.current
    val shareChooserTitle = stringResource(Res.string.preview_share_chooser_title)
    LaunchedEffect(Unit) {
        viewModel.shareRequests.collect { request ->
            fileSharer.share(request.paths, request.mimeType, shareChooserTitle)
        }
    }
}

@Composable
private fun SearchFilters(state: SearchUiState, viewModel: SearchViewModel) {
    val glass = LocalGlassBackdrop.current != null
    Column(
        modifier = Modifier.background(
            if (glass) Color.Transparent else MaterialTheme.colorScheme.background
        )
    ) {
        val filterScroll = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(filterScroll)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchFilterChip(
                selected = state.filters.backedUpOnly,
                onClick = { viewModel.setBackedUpOnly(!state.filters.backedUpOnly) },
                label = stringResource(Res.string.app_backed_up)
            )
            SearchFilterChip(
                selected = state.filters.notBackedUpOnly,
                onClick = { viewModel.setNotBackedUpOnly(!state.filters.notBackedUpOnly) },
                label = stringResource(Res.string.app_not_backed_up)
            )
            FileCategory.entries.forEach { category ->
                SearchFilterChip(
                    selected = state.filters.category == category,
                    onClick = {
                        viewModel.setCategory(
                            if (state.filters.category == category) null else category
                        )
                    },
                    label = category.label()
                )
            }
        }
        HorizontalScrollbar(filterScroll)
    }
}

@Composable
private fun SearchFilterChip(selected: Boolean, onClick: () -> Unit, label: String) {
    val backdrop = LocalGlassBackdrop.current
    if (backdrop == null) {
        FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
        return
    }
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = { Text(label) },
            shape = CircleShape,
            border = null,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = Color.Transparent,
                selectedContainerColor = Color.Transparent
            ),
            modifier = Modifier.liquidGlass(
                backdrop,
                if (selected) {
                    GlassStyles.indicator(MaterialTheme.colorScheme.secondaryContainer)
                } else {
                    GlassStyles.toolbarButton()
                }
            )
        )
    }
}

@Composable
private fun searchSelectionActions(
    state: SearchUiState,
    viewModel: SearchViewModel,
    onOpenFolder: (String, String?) -> Unit,
    onMove: () -> Unit,
    onCopy: () -> Unit,
    includeMove: Boolean
): List<MenuAction> {
    val selectedFile = state.selectedFiles.singleOrNull()
    val folderId = selectedFile?.folderId
    val organize = listOf(
        MenuAction(
            label = stringResource(
                if (state.allSelectedFavorite) {
                    Res.string.preview_remove_favorites
                } else {
                    Res.string.common_add_favorites
                }
            ),
            icon = if (state.allSelectedFavorite) Icons.Filled.Star else Icons.Filled.StarOutline
        ) { viewModel.favoriteSelected(!state.allSelectedFavorite) },
        MenuAction(
            label = stringResource(
                if (state.allSelectedAvailableOffline) {
                    Res.string.common_remove_from_offline
                } else {
                    Res.string.common_make_available_offline
                }
            ),
            icon = Icons.Filled.OfflinePin
        ) { viewModel.setSelectedAvailableOffline(!state.allSelectedAvailableOffline) },
        MenuAction(
            label = stringResource(Res.string.files_hide),
            icon = Icons.Filled.VisibilityOff
        ) { viewModel.hideSelected() },
        MenuAction(
            label = stringResource(
                if (state.allSelectedArchived) Res.string.preview_unarchive else Res.string.files_archive
            ),
            icon = if (state.allSelectedArchived) Icons.Filled.Unarchive else Icons.Filled.Archive
        ) { viewModel.archiveSelected(!state.allSelectedArchived) }
    )
    return buildList {
        if (folderId != null && !selectedFile.isArchived) {
            add(
                MenuAction(
                    label = stringResource(Res.string.search_open_folder),
                    icon = Icons.Filled.FolderOpen
                ) {
                    viewModel.clearSelection()
                    onOpenFolder(folderId, selectedFile.id)
                }
            )
        }
        add(
            MenuAction(
                label = stringResource(Res.string.common_share),
                icon = Icons.Filled.Share
            ) { viewModel.shareSelected() }
        )
        if (selectedFile != null) {
            add(
                MenuAction(
                    label = stringResource(Res.string.common_rename),
                    icon = Icons.Filled.DriveFileRenameOutline
                ) { viewModel.requestRenameSelected() }
            )
        }
        if (includeMove) {
            add(
                MenuAction(
                    label = stringResource(Res.string.files_move),
                    icon = Icons.AutoMirrored.Filled.DriveFileMove,
                    onClick = onMove
                )
            )
        }
        add(
            MenuAction(
                label = stringResource(Res.string.files_copy),
                icon = Icons.Filled.ContentCopy,
                onClick = onCopy
            )
        )
        if (state.capabilities.canDownload) {
            add(
                MenuAction(
                    label = stringResource(Res.string.common_storage_actions),
                    icon = Icons.Filled.Storage,
                    children = listOf(
                        MenuAction(
                            label = stringResource(Res.string.common_download),
                            icon = Icons.Filled.Download
                        ) { viewModel.downloadSelected() }
                    )
                )
            )
        }
        add(
            MenuAction(
                label = stringResource(Res.string.common_organize),
                icon = Icons.Filled.Tune,
                children = organize
            )
        )
        if (selectedFile != null) {
            add(
                MenuAction(
                    label = stringResource(Res.string.info_details),
                    icon = Icons.Outlined.Info
                ) { viewModel.showInfoForSelection() }
            )
        }
        add(
            MenuAction(
                label = stringResource(Res.string.common_move_trash),
                icon = Icons.Filled.DeleteOutline
            ) { viewModel.trashSelected() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchSelectionBar(
    state: SearchUiState,
    lifted: Boolean,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    viewModel: SearchViewModel,
    actions: List<MenuAction>,
    onMove: () -> Unit
) {
    TopAppBar(
        colors = liftedTopAppBarColors(lifted),
        title = {
            GlassToolbarTitle { Text(state.selection.size.toString()) }
        },
        navigationIcon = {
            GlassToolbarItem {
                IconButton(onClick = viewModel::clearSelection) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(Res.string.common_clear)
                    )
                }
            }
        },
        actions = {
            GlassToolbarItem {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = viewModel::selectAll) {
                        Icon(
                            Icons.Filled.SelectAll,
                            contentDescription = stringResource(Res.string.common_select_all)
                        )
                    }
                    IconButton(onClick = onMove) {
                        Icon(
                            Icons.AutoMirrored.Filled.DriveFileMove,
                            contentDescription = stringResource(Res.string.files_move)
                        )
                    }
                    Box {
                        IconButton(onClick = { onMenuExpandedChange(true) }) {
                            Icon(
                                Icons.Filled.MoreVert,
                                contentDescription = stringResource(Res.string.common_actions)
                            )
                        }
                        ActionMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { onMenuExpandedChange(false) },
                            actions = actions
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun SearchSectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(start = 4.dp, top = 8.dp, bottom = 6.dp)
            .semantics { heading() }
    )
}

