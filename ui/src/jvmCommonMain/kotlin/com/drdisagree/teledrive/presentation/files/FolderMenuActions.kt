package com.drdisagree.teledrive.presentation.files

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.components.ItemMenu
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.MenuToggle
import com.drdisagree.teledrive.presentation.components.itemMenuActions

@Composable
internal fun folderMenuActions(
    folder: DriveFolder,
    menu: FolderMenu,
    onDialog: (FolderDialogKind) -> Unit,
    onOpenParent: ((String) -> Unit)? = null
): List<MenuAction> {
    val parentId = folder.parentId

    return itemMenuActions(
        ItemMenu(
            openFolder = if (onOpenParent != null && parentId != null) ({ onOpenParent(parentId) }) else null,
            rename = { onDialog(FolderDialogKind.RENAME) },
            changeIcon = { onDialog(FolderDialogKind.ICON) },
            move = { onDialog(FolderDialogKind.MOVE) },
            download = { menu.download(folder.id) },
            favorite = MenuToggle(folder.isFavorite) { menu.change { setFolderFavorite(folder.id, it) } },
            offline = MenuToggle(folder.isAvailableOffline) { menu.setAvailableOffline(folder.id, it) },
            hidden = MenuToggle(folder.isHidden) { menu.change { setFolderHidden(folder.id, it) } },
            archived = MenuToggle(folder.isArchived) { menu.change { setFolderArchived(folder.id, it) } },
            details = { onDialog(FolderDialogKind.INFO) },
            trash = { onDialog(FolderDialogKind.TRASH) }
        )
    )
}
