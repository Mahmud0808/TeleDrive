package com.drdisagree.teledrive.presentation.duplicates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.AppBackHandler
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.FileListItem
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DuplicateGroup
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_clear_selection
import com.drdisagree.teledrive.resources.common_confirm_trash_count_title
import com.drdisagree.teledrive.resources.common_deselect_all
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_restore_trash_emptied
import com.drdisagree.teledrive.resources.common_select_all
import com.drdisagree.teledrive.resources.common_selection_count
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicatesScreen(
    onBack: () -> Unit,
    viewModel: DuplicateViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmTrash by remember { mutableStateOf(false) }
    var confirmCleanAll by remember { mutableStateOf(false) }
    val selectionMode = state.selectionMode
    val snackbarHostState = remember { SnackbarHostState() }

    AppBackHandler(enabled = selectionMode) { viewModel.clearSelection() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val result = snackbarHostState.showSnackbar(
                message = message.text,
                actionLabel = if (message.undoIds.isNotEmpty()) "Undo" else null,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undo(message.undoIds)
        }
    }

    if (confirmCleanAll) {
        ConfirmDialog(
            title = "Clean up all duplicates?",
            message = "Keeps one copy of each content-hash match and moves ${state.extraCopies} extra " +
                    "copies (${Formatters.bytes(state.reclaimableBytes)}) to Trash. The removed " +
                    "copies are marked as ignored first, so a later storage scan will not " +
                    "upload them again. Name-and-size matches are not cleaned automatically; " +
                    "they may contain different content. Files on your phone storage are not touched.",
            confirmLabel = "Clean all",
            destructive = true,
            onConfirm = {
                confirmCleanAll = false
                viewModel.cleanAll()
            },
            onDismiss = { confirmCleanAll = false }
        )
    }

    if (confirmTrash) {
        ConfirmDialog(
            title = stringResource(
                Res.string.common_confirm_trash_count_title,
                state.selectionCount
            ),
            message = stringResource(Res.string.common_restore_trash_emptied) +
                    "\n\nThe removed copies are marked as ignored so they will not upload again.",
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle {
                        Text(
                            text = if (selectionMode) {
                                stringResource(Res.string.common_selection_count, state.selectionCount)
                            } else {
                                "Duplicates"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconButton(
                            onClick = { if (selectionMode) viewModel.clearSelection() else onBack() }
                        ) {
                            Icon(
                                imageVector = if (selectionMode) {
                                    Icons.Filled.Close
                                } else {
                                    Icons.AutoMirrored.Filled.ArrowBack
                                },
                                contentDescription = stringResource(
                                    if (selectionMode) Res.string.common_clear_selection
                                    else Res.string.common_back
                                )
                            )
                        }
                    }
                },
                actions = {
                    if (selectionMode || state.groups.isNotEmpty()) {
                        GlassToolbarItem {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!selectionMode && state.groups.isNotEmpty()) {
                                    IconButton(onClick = viewModel::selectExtraCopies) {
                                        Icon(
                                            imageVector = Icons.Filled.FilterNone,
                                            contentDescription = "Select extra copies"
                                        )
                                    }
                                }
                                if (selectionMode) {
                                    IconButton(onClick = viewModel::selectAll) {
                                        Icon(
                                            imageVector = if (state.groups.all { group ->
                                                    group.files.all { it.id in state.selection }
                                                }
                                            ) {
                                                Icons.Filled.Deselect
                                            } else {
                                                Icons.Filled.SelectAll
                                            },
                                            contentDescription = stringResource(
                                                if (state.groups.all { group ->
                                                        group.files.all { it.id in state.selection }
                                                    }
                                                ) {
                                                    Res.string.common_deselect_all
                                                } else {
                                                    Res.string.common_select_all
                                                }
                                            )
                                        )
                                    }
                                    IconButton(onClick = { confirmTrash = true }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = stringResource(Res.string.common_move_trash)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.loading -> LoadingState(modifier = Modifier.padding(padding))

            state.groups.isEmpty() -> EmptyState(
                icon = Icons.Outlined.ContentCopy,
                title = "Duplicates",
                description = "No duplicate files. Copies of the same photo or document show up " +
                    "here, so you can keep one and delete the rest.",
                modifier = Modifier.padding(padding)
            )

            else -> Box {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        end = 8.dp,
                        top = 8.dp + padding.calculateTopPadding(),
                        bottom = 16.dp + padding.calculateBottomPadding()
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item(key = "summary") {
                        CleanupSummaryCard(
                            groups = state.groups.size,
                            extraCopies = state.extraCopies,
                            reclaimableBytes = state.reclaimableBytes,
                            working = state.working,
                            enabled = !selectionMode && !state.working,
                            onCleanAll = { confirmCleanAll = true },
                            modifier = Modifier.animateItem()
                        )
                    }
                    state.groups.forEach { group ->
                        val keeper = group.suggestedKeeper()
                        item(key = "header-${group.key}") {
                            GroupHeader(
                                group = group,
                                showAction = !selectionMode && !state.working && group.isContentMatch,
                                onKeepSuggested = { viewModel.keepOnly(group.key, keeper.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                        group.files.forEach { file ->
                            item(key = "file-${group.key}-${file.id}") {
                                Column(modifier = Modifier.animateItem()) {
                                    FileListItem(
                                        file = file,
                                        selected = file.id in state.selection,
                                        selectionMode = selectionMode,
                                        onClick = { viewModel.toggleSelection(file.id) },
                                        onLongClick = { viewModel.toggleSelection(file.id) },
                                        checked = file.id in state.selection
                                    )
                                    CopyActions(
                                        file = file,
                                        suggested = file.id == keeper.id,
                                        showActions = !selectionMode && !state.working && group.isContentMatch,
                                        onKeep = { viewModel.keepOnly(group.key, file.id) },
                                        onDelete = { viewModel.trashOne(file.id) }
                                    )
                                }
                            }
                        }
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
}

@Composable
private fun CleanupSummaryCard(
    groups: Int,
    extraCopies: Int,
    reclaimableBytes: Long,
    working: Boolean,
    enabled: Boolean,
    onCleanAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "$groups files have copies",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$extraCopies extra copies · ${Formatters.bytes(reclaimableBytes)} " +
                        "in content-matched groups can be moved to Trash. Name-and-size matches need review.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(12.dp))
            if (working) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                Button(
                    onClick = onCleanAll,
                    enabled = enabled && extraCopies > 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Clean all · keep 1 of each")
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(
    group: DuplicateGroup,
    showAction: Boolean,
    onKeepSuggested: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 4.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (group.isContentMatch) {
                    "${group.count} content matches · ${Formatters.bytes(group.wastedBytes)} extra"
                } else {
                    "${group.count} name-and-size matches · content may differ"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showAction) {
            OutlinedButton(onClick = onKeepSuggested) {
                Text("Keep 1", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Where the copy lives, plus "keep only this" and "delete this" for a single copy. */
@Composable
private fun CopyActions(
    file: DriveFile,
    suggested: Boolean,
    showActions: Boolean,
    onKeep: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 74.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (suggested) {
                Text(
                    text = "Suggested to keep",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = file.localPath ?: "Only in cloud",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showActions) {
            TextButton(onClick = onKeep) {
                Text("Keep this", style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete this copy",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
