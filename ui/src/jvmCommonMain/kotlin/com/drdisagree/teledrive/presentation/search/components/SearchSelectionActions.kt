package com.drdisagree.teledrive.presentation.search.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.forwardSavedMenuAction
import com.drdisagree.teledrive.presentation.search.SearchUiState
import com.drdisagree.teledrive.presentation.search.SearchViewModel
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_add_favorites
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.common_free_space
import com.drdisagree.teledrive.resources.common_make_available_offline
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_organize
import com.drdisagree.teledrive.resources.common_remove_from_offline
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_share
import com.drdisagree.teledrive.resources.common_storage_actions
import com.drdisagree.teledrive.resources.files_archive
import com.drdisagree.teledrive.resources.files_copy
import com.drdisagree.teledrive.resources.files_hide
import com.drdisagree.teledrive.resources.files_move
import com.drdisagree.teledrive.resources.info_details
import com.drdisagree.teledrive.resources.preview_remove_favorites
import com.drdisagree.teledrive.resources.preview_unarchive
import com.drdisagree.teledrive.resources.search_open_folder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun searchSelectionActions(
    state: SearchUiState,
    viewModel: SearchViewModel,
    onOpenFolder: (String, String?) -> Unit,
    onMove: () -> Unit,
    onCopy: () -> Unit,
    onFreeUpSpace: () -> Unit,
    includeMove: Boolean
): List<MenuAction> {
    val selectedFile = state.selectedFiles.singleOrNull()
    val folderId = selectedFile?.folderId

    val storage = buildList {
        if (state.capabilities.canDownload) {
            add(
                MenuAction(
                    label = stringResource(Res.string.common_download),
                    icon = Icons.Filled.Download
                ) { viewModel.downloadSelected() }
            )
        }

        if (state.capabilities.canFreeUpSpace) {
            add(
                MenuAction(
                    label = stringResource(Res.string.common_free_space),
                    icon = Icons.Filled.CleaningServices,
                    onClick = onFreeUpSpace
                )
            )
        }
    }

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

        forwardSavedMenuAction(viewModel::requestForwardSelected)
            .takeIf { state.capabilities.canForwardToSaved }
            ?.let(::add)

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

        if (storage.isNotEmpty()) {
            add(
                MenuAction(
                    label = stringResource(Res.string.common_storage_actions),
                    icon = Icons.Filled.Storage,
                    children = storage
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
