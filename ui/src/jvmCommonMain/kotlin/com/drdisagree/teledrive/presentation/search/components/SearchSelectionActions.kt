package com.drdisagree.teledrive.presentation.search.components

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.presentation.components.ItemMenu
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.MenuToggle
import com.drdisagree.teledrive.presentation.components.itemMenuActions
import com.drdisagree.teledrive.presentation.components.openInTelegramAction
import com.drdisagree.teledrive.presentation.search.SearchUiState
import com.drdisagree.teledrive.presentation.search.SearchViewModel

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

    val capabilities = state.capabilities

    return itemMenuActions(
        ItemMenu(
            share = viewModel::shareSelected,
            openFolder = if (folderId != null && !selectedFile.isArchived) {
                {
                    viewModel.clearSelection()
                    onOpenFolder(folderId, selectedFile.id)
                }
            } else {
                null
            },
            openInTelegram = openInTelegramAction(capabilities.soleTelegramLink, viewModel::clearSelection),
            rename = viewModel::requestRenameSelected.takeIf { selectedFile != null },
            move = onMove.takeIf { includeMove },
            copy = onCopy,
            download = viewModel::downloadSelected.takeIf { capabilities.canDownload },
            freeUpSpace = onFreeUpSpace.takeIf { capabilities.canFreeUpSpace },
            favorite = MenuToggle(state.allSelectedFavorite, viewModel::favoriteSelected),
            offline = MenuToggle(state.allSelectedAvailableOffline, viewModel::setSelectedAvailableOffline),
            hidden = MenuToggle(on = false) { viewModel.hideSelected() },
            archived = MenuToggle(state.allSelectedArchived, viewModel::archiveSelected),
            details = viewModel::showInfoForSelection.takeIf { selectedFile != null },
            trash = viewModel::trashSelected
        )
    )
}
