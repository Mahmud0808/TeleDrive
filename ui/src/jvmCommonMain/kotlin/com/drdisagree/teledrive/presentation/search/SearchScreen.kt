package com.drdisagree.teledrive.presentation.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.drdisagree.teledrive.presentation.common.AppBackHandler
import com.drdisagree.teledrive.presentation.common.dateFor
import com.drdisagree.teledrive.presentation.common.isInitialLoad
import com.drdisagree.teledrive.presentation.components.CollectionShortcuts
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.FileInfoSheet
import com.drdisagree.teledrive.presentation.components.FileListItem
import com.drdisagree.teledrive.presentation.components.FolderRow
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LazyIndexLocator
import com.drdisagree.teledrive.presentation.components.LocalCanEdit
import com.drdisagree.teledrive.presentation.components.PointerMenu
import com.drdisagree.teledrive.presentation.components.RenameDialog
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.keyboardCollection
import com.drdisagree.teledrive.presentation.components.keyboardCollectionItem
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.pointerBackground
import com.drdisagree.teledrive.presentation.components.rememberKeyboardCollection
import com.drdisagree.teledrive.presentation.components.rememberPointerItems
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.components.skeleton.CollectionSkeleton
import com.drdisagree.teledrive.presentation.downloads.DownloadConflictDialog
import com.drdisagree.teledrive.presentation.files.FolderDialogTarget
import com.drdisagree.teledrive.presentation.files.FolderMenuDialogs
import com.drdisagree.teledrive.presentation.files.FolderPickerHost
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalFileSharer
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.preview.PreviewSequence
import com.drdisagree.teledrive.presentation.search.components.SearchFilters
import com.drdisagree.teledrive.presentation.search.components.SearchSectionHeader
import com.drdisagree.teledrive.presentation.search.components.SearchSelectionBar
import com.drdisagree.teledrive.presentation.search.components.searchSelectionActions
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_no_results
import com.drdisagree.teledrive.resources.app_nothing_matches_search
import com.drdisagree.teledrive.resources.app_search_drive
import com.drdisagree.teledrive.resources.app_search_files
import com.drdisagree.teledrive.resources.app_search_name_filter_type
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_clear
import com.drdisagree.teledrive.resources.common_confirm_trash_count_title
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_restore_trash_emptied
import com.drdisagree.teledrive.resources.files_copy_here
import com.drdisagree.teledrive.resources.files_copy_to
import com.drdisagree.teledrive.resources.files_delete_local
import com.drdisagree.teledrive.resources.files_delete_local_copies
import com.drdisagree.teledrive.resources.files_move_here
import com.drdisagree.teledrive.resources.files_move_to
import com.drdisagree.teledrive.resources.files_only_files_verified_telegram
import com.drdisagree.teledrive.resources.files_rename_file
import com.drdisagree.teledrive.resources.preview_share_chooser_title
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
    val results = viewModel.pagedResults.collectAsLazyPagingItems()

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)
    var showSelectionMenu by remember { mutableStateOf(false) }
    var showMovePicker by remember { mutableStateOf(false) }
    var showCopyPicker by remember { mutableStateOf(false) }
    var confirmDeleteLocal by remember { mutableStateOf(false) }

    var confirmTrash by remember { mutableStateOf(false) }
    var folderDialog by remember { mutableStateOf<FolderDialogTarget?>(null) }

    val loadedFolder by viewModel.soleFolder.collectAsStateWithLifecycle()
    val soleFolder = state.selectedFolders.singleOrNull()
        ?.takeIf { state.selectionCount == 1 }
        ?.let { folder -> loadedFolder?.takeIf { it.id == folder.id } ?: folder }

    AppBackHandler(enabled = state.selectionMode) { viewModel.clearSelection() }

    FolderMenuDialogs(
        target = folderDialog,
        menu = viewModel.folderMenu,
        loadChildren = viewModel::childFolders,
        searchFolders = viewModel::findFolders,
        createFolder = viewModel::createFolderIn,
        onDismiss = { folderDialog = null }
    )

    val folderStart = if (state.folders.isNotEmpty()) 1 else 0
    val fileStart = if (state.folders.isNotEmpty()) {
        folderStart + state.folders.size + if (results.itemCount > 0) 1 else 0
    } else {
        0
    }

    val resultIdAt: (Int) -> String? = { index ->
        if (index in 0 until results.itemCount) results.peek(index)?.id else null
    }
    val folderIdAt: (Int) -> String? = { index -> state.folders.getOrNull(index)?.id }
    val fileIdAt: (Int) -> String? = { index -> resultIdAt(index - state.folders.size) }
    val itemAtRow: (Int) -> Int? = { row ->
        when {
            row >= fileStart -> row - fileStart + state.folders.size
            row - folderStart in state.folders.indices -> row - folderStart
            else -> null
        }
    }
    val toggleAt: (Int) -> Unit = { index ->
        val folderId = folderIdAt(index)
        if (folderId != null) {
            viewModel.toggleFolderSelection(folderId)
        } else {
            fileIdAt(index)?.let(viewModel::toggleSelection)
        }
    }
    val requestTrash = {
        if (state.folderInSelection) confirmTrash = true else viewModel.trashSelected()
    }

    val keyboard = rememberKeyboardCollection(listState) { index ->
        index >= fileStart || index in folderStart until folderStart + state.folders.size
    }

    val pointerActions = if (state.selectionMode) {
        searchSelectionActions(
            state = state,
            soleFolder = soleFolder,
            viewModel = viewModel,
            onOpenFolder = onOpenFolder,
            onFolderDialog = { kind -> folderDialog = soleFolder?.let { FolderDialogTarget(kind, it) } },
            onMove = { showMovePicker = true },
            onCopy = { showCopyPicker = true },
            onFreeUpSpace = { confirmDeleteLocal = true },
            onTrash = requestTrash,
            includeMove = true
        )
    } else {
        emptyList()
    }

    val selectionActions = if (state.selectionMode) {
        searchSelectionActions(
            state = state,
            soleFolder = soleFolder,
            viewModel = viewModel,
            onOpenFolder = onOpenFolder,
            onFolderDialog = { kind -> folderDialog = soleFolder?.let { FolderDialogTarget(kind, it) } },
            onMove = { showMovePicker = true },
            onCopy = { showCopyPicker = true },
            onFreeUpSpace = { confirmDeleteLocal = true },
            onTrash = requestTrash,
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

    val openResult: (Int) -> Unit = { index ->
        resultIdAt(index)?.let { fileId ->
            onOpenFile(
                fileId,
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

    val openFolder: (String) -> Unit = { folderId ->
        viewModel.clearSelection()
        onOpenFolder(folderId, null)
    }

    val locator = remember { LazyIndexLocator() }
    val clickSelection by viewModel.clickSelection.collectAsStateWithLifecycle()
    val pointerItems = rememberPointerItems(
        resetKey = state.query,
        selectionActive = state.selectionMode,
        itemCount = state.folders.size + results.itemCount,
        clickSelection = clickSelection,
        isSelected = { index ->
            folderIdAt(index)?.let { it in state.folderSelection } ?: (fileIdAt(index) in state.selection)
        },
        selectOnly = { index, byClick ->
            viewModel.selectOnly(fileIdAt(index), folderIdAt(index), byClick)
        },
        toggle = toggleAt,
        selectRange = { range ->
            viewModel.selectRange(range.mapNotNull(fileIdAt), range.mapNotNull(folderIdAt))
        },
        open = { index ->
            val folderId = folderIdAt(index)
            if (folderId != null) openFolder(folderId) else openResult(index - state.folders.size)
        },
        isSelectable = { folderIdAt(it) != null || fileIdAt(it) != null },
        indexAt = { at -> locator.indexAt(listState, at)?.let(itemAtRow) },
        onContextMenu = { at, created ->
            contextMenuAt = at
            contextCreatedSelection = created
        }
    )

    val pointerItem = pointerItems.item
    val ticks = !pointerItems.clickSelection

    val shortcuts = CollectionShortcuts(
        onToggleSelect = { row -> itemAtRow(row)?.let(toggleAt) },
        onSelectAll = viewModel::selectAll,
        onDelete = { row ->
            if (!state.selectionMode) itemAtRow(row)?.let(toggleAt)

            if (state.folderInSelection || itemAtRow(row)?.let(folderIdAt) != null) {
                confirmTrash = true
            } else {
                viewModel.trashSelected()
            }
        },
        onBack = onBack,
        onClear = if (state.selectionMode) viewModel::clearSelection else null
    ).editableIf(LocalCanEdit.current)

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
                                            IconTooltip(label = stringResource(Res.string.common_clear)) {
                                                IconButton(onClick = { viewModel.setQuery("") }) {
                                                    Icon(
                                                        Icons.Filled.Close,
                                                        contentDescription = stringResource(Res.string.common_clear)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        },
                        navigationIcon = {
                            GlassToolbarItem {
                                IconTooltip(label = stringResource(Res.string.common_back)) {
                                    IconButton(onClick = onBack) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(Res.string.common_back)
                                        )
                                    }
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
                    state.searched && results.isInitialLoad -> CollectionSkeleton(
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

                    results.itemCount == 0 && state.folders.isEmpty() -> EmptyState(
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
                                    state.folders.size + results.itemCount,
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
                                        archived = folder.id in state.archivedFolderIds,
                                        selected = folder.id in state.folderSelection,
                                        checked = folder.id in state.folderSelection && ticks,
                                        onClick = {
                                            if (state.selectionMode && !pointer) {
                                                viewModel.toggleFolderSelection(folder.id)
                                            } else {
                                                openFolder(folder.id)
                                            }
                                        },
                                        onLongClick = { if (!pointer) viewModel.toggleFolderSelection(folder.id) },
                                        modifier = Modifier
                                            .then(pointerItem(index))
                                            .keyboardCollectionItem(keyboard, folderStart + index, index)
                                            .animateItem()
                                    )
                                }

                                if (results.itemCount > 0) {
                                    item(key = "files_header") {
                                        SearchSectionHeader(
                                            title = stringResource(Res.string.search_section_files),
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }

                            items(
                                count = results.itemCount,
                                key = results.itemKey { it.id }
                            ) { index ->
                                val file = results[index] ?: return@items

                                FileListItem(
                                    file = file,
                                    archived = state.isArchived(file),
                                    date = file.dateFor(state.filters.sortField),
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
                                        .then(pointerItem(state.folders.size + index))
                                        .keyboardCollectionItem(
                                            keyboard,
                                            fileStart + index,
                                            state.folders.size + index
                                        )
                                        .animateItem()
                                )
                            }
                        }

                        VerticalScrollbar(
                            listState,
                            PaddingValues(
                                top = topPadding,
                                bottom = padding.calculateBottomPadding()
                            )
                        )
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
            searchFolders = viewModel::findFolders,
            createFolder = viewModel::createFolderIn,
            onConfirm = { target ->
                showMovePicker = false
                showCopyPicker = false
                if (moving) viewModel.moveSelected(target) else viewModel.copySelected(target)
            },
            onDismiss = {
                showMovePicker = false
                showCopyPicker = false
            },
            excludedFolderIds = state.folderSelection
        )
    }

    if (confirmTrash) {
        ConfirmDialog(
            title = stringResource(Res.string.common_confirm_trash_count_title, state.selectionCount),
            message = stringResource(Res.string.common_restore_trash_emptied),
            confirmLabel = stringResource(Res.string.common_move_trash),
            destructive = true,
            onConfirm = {
                confirmTrash = false
                viewModel.trashSelected()
            },
            onDismiss = { confirmTrash = false }
        )
    }

    DownloadConflictDialog(viewModel.downloadPrompt)

    if (confirmDeleteLocal) {
        ConfirmDialog(
            title = stringResource(Res.string.files_delete_local_copies),
            message = stringResource(Res.string.files_only_files_verified_telegram),
            confirmLabel = stringResource(Res.string.files_delete_local),
            destructive = true,
            onConfirm = {
                confirmDeleteLocal = false
                viewModel.deleteLocalCopies()
            },
            onDismiss = { confirmDeleteLocal = false }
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

    val deleteConsentLauncher = LocalDeleteConsentLauncher.current

    LaunchedEffect(Unit) {
        viewModel.deleteConsentRequests.collect { request ->
            deleteConsentLauncher.launch(request) { granted ->
                if (granted) viewModel.retryLocalCopyRemoval()
            }
        }
    }
}
