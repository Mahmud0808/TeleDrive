package com.drdisagree.teledrive.presentation.search.components

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.components.ItemMenu
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.MenuToggle
import com.drdisagree.teledrive.presentation.components.itemMenuActions
import com.drdisagree.teledrive.presentation.components.openInTelegramAction
import com.drdisagree.teledrive.presentation.files.FolderDialogKind
import com.drdisagree.teledrive.presentation.search.SearchUiState
import com.drdisagree.teledrive.presentation.search.SearchViewModel

@Composable
internal fun searchSelectionActions(
    state: SearchUiState,
    soleFolder: DriveFolder?,
    viewModel: SearchViewModel,
    onOpenFolder: (String, String?) -> Unit,
    onFolderDialog: (FolderDialogKind) -> Unit,
    onMove: () -> Unit,
    onCopy: () -> Unit,
    onFreeUpSpace: () -> Unit,
    onTrash: () -> Unit,
    includeMove: Boolean
): List<MenuAction> {
    val capabilities = state.capabilities
    val shared = ItemMenu(
        move = onMove.takeIf { includeMove },
        download = viewModel::downloadSelected.takeIf { state.folderInSelection || capabilities.canDownload },
        freeUpSpace = onFreeUpSpace
            .takeIf { capabilities.canFreeUpSpace || state.foldersCanFreeUpSpace },
        favorite = MenuToggle(state.allSelectedFavorite, viewModel::favoriteSelected),
        offline = MenuToggle(state.allSelectedAvailableOffline, viewModel::setSelectedAvailableOffline),
        hidden = MenuToggle(state.allSelectedHidden, viewModel::hideSelected),
        archived = MenuToggle(state.allSelectedArchived, viewModel::archiveSelected),
        trash = onTrash
    )

    return itemMenuActions(
        when {
            soleFolder != null -> shared.forFolder(soleFolder, viewModel, onOpenFolder, onFolderDialog)
            state.folderInSelection -> shared
            else -> shared.forFiles(state, viewModel, onOpenFolder).copy(copy = onCopy)
        }
    )
}

private fun ItemMenu.forFolder(
    folder: DriveFolder,
    viewModel: SearchViewModel,
    onOpenFolder: (String, String?) -> Unit,
    onFolderDialog: (FolderDialogKind) -> Unit
): ItemMenu {
    val openDialog: (FolderDialogKind) -> Unit = { kind ->
        onFolderDialog(kind)
        viewModel.clearSelection()
    }

    return copy(
        openFolder = folder.parentId?.let { parentId ->
            {
                viewModel.clearSelection()
                onOpenFolder(parentId, null)
            }
        },
        rename = { openDialog(FolderDialogKind.RENAME) },
        changeIcon = { openDialog(FolderDialogKind.ICON) },
        details = { openDialog(FolderDialogKind.INFO) }
    )
}

@Composable
private fun ItemMenu.forFiles(
    state: SearchUiState,
    viewModel: SearchViewModel,
    onOpenFolder: (String, String?) -> Unit
): ItemMenu {
    val file = state.selectedFiles.singleOrNull()
    val folderId = file?.folderId?.takeUnless { file.isArchived }

    return copy(
        share = viewModel::shareSelected,
        openFolder = folderId?.let { id ->
            {
                viewModel.clearSelection()
                onOpenFolder(id, file.id)
            }
        },
        openInTelegram = openInTelegramAction(
            state.capabilities.soleTelegramLink,
            viewModel::clearSelection
        ),
        rename = viewModel::requestRenameSelected.takeIf { file != null },
        details = viewModel::showInfoForSelection.takeIf { file != null }
    )
}
