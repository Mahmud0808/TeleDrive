package com.drdisagree.teledrive.presentation.collection

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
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
import com.drdisagree.teledrive.presentation.components.FileListItem
import com.drdisagree.teledrive.presentation.components.FolderRow
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LocalCanEdit
import com.drdisagree.teledrive.presentation.components.SortMenu
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.keyboardCollection
import com.drdisagree.teledrive.presentation.components.keyboardCollectionItem
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberDragSelect
import com.drdisagree.teledrive.presentation.components.rememberKeyboardCollection
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.components.skeleton.CollectionSkeleton
import com.drdisagree.teledrive.presentation.navigation.TopLevelDestination
import com.drdisagree.teledrive.presentation.preview.PreviewSequence
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.collection_empty_title
import com.drdisagree.teledrive.resources.collection_offline_download_missing
import com.drdisagree.teledrive.resources.collection_remove_from
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_clear_selection
import com.drdisagree.teledrive.resources.common_confirm_trash_count_title
import com.drdisagree.teledrive.resources.common_deselect_all
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_restore_trash_emptied
import com.drdisagree.teledrive.resources.common_select_all
import com.drdisagree.teledrive.resources.common_selection_count
import com.drdisagree.teledrive.resources.files_sort
import com.drdisagree.teledrive.resources.files_unhide
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    onBack: () -> Unit,
    onOpenFile: (String, PreviewSequence) -> Unit,
    onOpenFolder: (String) -> Unit,
    viewModel: CollectionViewModel = koinViewModel()
) {
    if (viewModel.type == CollectionType.HIDDEN || viewModel.type == CollectionType.ARCHIVED) {
        CollectionSections(viewModel.type == CollectionType.ARCHIVED, onBack, onOpenFile) { onShowGallery ->
            CollectionFiles(onBack, onOpenFile, onOpenFolder, viewModel, onShowGallery)
        }
    } else {
        CollectionFiles(onBack, onOpenFile, onOpenFolder, viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectionFiles(
    onBack: () -> Unit,
    onOpenFile: (String, PreviewSequence) -> Unit,
    onOpenFolder: (String) -> Unit,
    viewModel: CollectionViewModel,
    onShowGallery: (() -> Unit)? = null
) {
    val files = viewModel.files.collectAsLazyPagingItems()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val folderSelection by viewModel.folderSelection.collectAsStateWithLifecycle()
    val selectionMode = selection.isNotEmpty() || folderSelection.isNotEmpty()
    val selectionCount = selection.size + folderSelection.size
    val allSelected by viewModel.allSelected.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val missingCount by viewModel.missingCount.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val previewSequence by viewModel.previewSequence.collectAsStateWithLifecycle()
    val offline = viewModel.type == CollectionType.AVAILABLE_OFFLINE
    val canEdit = LocalCanEdit.current
    var confirmTrash by remember { mutableStateOf(false) }

    AppBackHandler(enabled = selectionMode) { viewModel.clearSelection() }

    if (confirmTrash) {
        ConfirmDialog(
            title = stringResource(Res.string.common_confirm_trash_count_title, selectionCount),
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

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle {
                        Text(
                            text = if (selectionMode) {
                                stringResource(Res.string.common_selection_count, selectionCount)
                            } else {
                                stringResource(viewModel.type.titleRes)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        val navigationLabel = if (selectionMode) {
                            stringResource(Res.string.common_clear_selection)
                        } else {
                            stringResource(Res.string.common_back)
                        }

                        IconTooltip(label = navigationLabel) {
                            IconButton(
                                onClick = { if (selectionMode) viewModel.clearSelection() else onBack() }
                            ) {
                                Icon(
                                    imageVector = if (selectionMode) {
                                        Icons.Filled.Close
                                    } else {
                                        Icons.AutoMirrored.Filled.ArrowBack
                                    },
                                    contentDescription = navigationLabel
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (!selectionMode && onShowGallery != null) {
                        GlassToolbarItem {
                            val galleryLabel = stringResource(TopLevelDestination.GALLERY.labelRes)

                            IconTooltip(label = galleryLabel) {
                                IconButton(onClick = onShowGallery) {
                                    Icon(
                                        TopLevelDestination.GALLERY.selectedIcon,
                                        contentDescription = galleryLabel
                                    )
                                }
                            }
                        }
                    }

                    if (!selectionMode) {
                        GlassToolbarItem {
                            var showSortMenu by remember { mutableStateOf(false) }

                            Box {
                                IconTooltip(label = stringResource(Res.string.files_sort)) {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = stringResource(Res.string.files_sort)
                                        )
                                    }
                                }

                                SortMenu(
                                    expanded = showSortMenu,
                                    current = sort.first,
                                    direction = sort.second,
                                    onDismiss = { showSortMenu = false },
                                    onSelect = { field, direction ->
                                        showSortMenu = false
                                        viewModel.setSort(field, direction)
                                    }
                                )
                            }
                        }
                    }

                    if (selectionMode || missingCount > 0) {
                        GlassToolbarItem {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedVisibility(
                                    visible = !selectionMode && missingCount > 0,
                                    enter = fadeIn() + scaleIn(),
                                    exit = fadeOut() + scaleOut()
                                ) {
                                    val downloadLabel = stringResource(Res.string.collection_offline_download_missing)

                                    IconTooltip(label = downloadLabel) {
                                        IconButton(onClick = viewModel::downloadMissing) {
                                            Icon(
                                                Icons.Filled.CloudDownload,
                                                contentDescription = downloadLabel
                                            )
                                        }
                                    }
                                }

                                if (selectionMode) {
                                    val selectAllLabel = if (allSelected) {
                                        stringResource(Res.string.common_deselect_all)
                                    } else {
                                        stringResource(Res.string.common_select_all)
                                    }

                                    IconTooltip(label = selectAllLabel) {
                                        IconButton(
                                            onClick = {
                                                if (allSelected) viewModel.clearSelection() else viewModel.selectAll()
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (allSelected) {
                                                    Icons.Filled.Deselect
                                                } else {
                                                    Icons.Filled.SelectAll
                                                },
                                                contentDescription = selectAllLabel
                                            )
                                        }
                                    }

                                    if (canEdit && viewModel.type == CollectionType.HIDDEN) {
                                        IconTooltip(label = stringResource(Res.string.files_unhide)) {
                                            IconButton(onClick = viewModel::removeFromCollection) {
                                                Icon(
                                                    Icons.Filled.Visibility,
                                                    contentDescription = stringResource(Res.string.files_unhide)
                                                )
                                            }
                                        }
                                    } else if (canEdit || offline) {
                                        val removeLabel = stringResource(
                                            Res.string.collection_remove_from,
                                            stringResource(viewModel.type.titleRes)
                                        )

                                        IconTooltip(label = removeLabel) {
                                            IconButton(onClick = viewModel::removeFromCollection) {
                                                Icon(
                                                    Icons.Filled.RemoveCircleOutline,
                                                    contentDescription = removeLabel
                                                )
                                            }
                                        }
                                    }

                                    if (canEdit) {
                                        IconTooltip(label = stringResource(Res.string.common_move_trash)) {
                                            IconButton(onClick = { confirmTrash = true }) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = stringResource(Res.string.common_move_trash)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (files.isInitialLoad) {
            CollectionSkeleton(
                columns = 1,
                contentPadding = PaddingValues(
                    start = 8.dp,
                    end = 8.dp,
                    top = 8.dp + padding.calculateTopPadding(),
                    bottom = 8.dp + padding.calculateBottomPadding()
                )
            )
            return@GlassScaffold
        }

        if (files.itemCount == 0 && folders.isEmpty()) {
            EmptyState(
                icon = viewModel.type.icon,
                title = stringResource(
                    Res.string.collection_empty_title,
                    stringResource(viewModel.type.titleRes).lowercase()
                ),
                description = stringResource(viewModel.type.emptyMessageRes),
                modifier = Modifier.padding(padding)
            )
            return@GlassScaffold
        }

        val dragSelect = rememberDragSelect(
            listState = listState,
            onStart = viewModel::startRangeSelection,
            onRange = { range ->
                val folderIds = mutableListOf<String>()
                val fileIds = mutableListOf<String>()

                for (index in range) {
                    if (index < folders.size) {
                        folderIds += folders[index].id
                    } else {
                        val fileIndex = index - folders.size
                        if (fileIndex < files.itemCount) {
                            files.peek(fileIndex)?.let { fileIds += it.id }
                        }
                    }
                }

                viewModel.extendRangeSelection(fileIds, folderIds)
            },
            onEnd = viewModel::endRangeSelection
        )

        val keyboard = rememberKeyboardCollection(listState)

        val toggleAt: (Int) -> Unit = { index ->
            if (index < folders.size) {
                viewModel.toggleFolderSelection(folders[index].id)
            } else {
                files.peek(index - folders.size)?.let { viewModel.toggleSelection(it.id) }
            }
        }

        val shortcuts = CollectionShortcuts(
            onToggleSelect = toggleAt,
            onSelectAll = viewModel::selectAll,
            onDelete = { index ->
                if (!selectionMode) toggleAt(index)
                confirmTrash = true
            },
            onBack = onBack,
            onClear = if (selectionMode) viewModel::clearSelection else null
        ).editableIf(canEdit)

        Box {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .keyboardCollection(keyboard, folders.size + files.itemCount, shortcuts)
                    .then(dragSelect),
                contentPadding = PaddingValues(
                    start = 8.dp,
                    end = 8.dp,
                    top = 8.dp + padding.calculateTopPadding(),
                    bottom = 8.dp + padding.calculateBottomPadding()
                )
            ) {
                itemsIndexed(folders, key = { _, it -> "folder-${it.id}" }) { index, folder ->
                    FolderRow(
                        folder = folder,
                        selected = folder.id in folderSelection,
                        showFavorite = viewModel.type != CollectionType.FAVORITES,
                        showAvailableOffline = !offline,
                        onClick = {
                            if (selectionMode) viewModel.toggleFolderSelection(folder.id)
                            else onOpenFolder(folder.id)
                        },
                        onLongClick = { viewModel.toggleFolderSelection(folder.id) },
                        modifier = Modifier
                            .keyboardCollectionItem(keyboard, index)
                            .animateItem()
                    )
                }

                items(
                    count = files.itemCount,
                    key = files.itemKey { it.id }
                ) { index ->
                    val file = files[index] ?: return@items

                    FileListItem(
                        file = file,
                        date = file.dateFor(sort.first),
                        selected = file.id in selection,
                        selectionMode = selectionMode,
                        onClick = {
                            if (selectionMode) viewModel.toggleSelection(file.id)
                            else onOpenFile(file.id, previewSequence)
                        },
                        onLongClick = { viewModel.toggleSelection(file.id) },
                        showFavorite = viewModel.type != CollectionType.FAVORITES,
                        showAvailableOffline = !offline,
                        status = if (offline) {
                            {
                                OfflineFileStatus(
                                    onDevice = file.hasLocalCopy,
                                    downloading = file.id in downloads,
                                    progress = downloads[file.id]
                                )
                            }
                        } else {
                            null
                        },
                        modifier = Modifier
                            .keyboardCollectionItem(keyboard, folders.size + index)
                            .animateItem()
                    )
                }
            }

            VerticalScrollbar(
                listState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }
}
