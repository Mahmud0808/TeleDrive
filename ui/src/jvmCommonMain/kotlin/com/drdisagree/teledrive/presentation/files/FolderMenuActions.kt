package com.drdisagree.teledrive.presentation.files

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_add_favorites
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.common_make_available_offline
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_organize
import com.drdisagree.teledrive.resources.common_remove_from_offline
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_storage_actions
import com.drdisagree.teledrive.resources.files_archive
import com.drdisagree.teledrive.resources.files_change_icon
import com.drdisagree.teledrive.resources.files_hide
import com.drdisagree.teledrive.resources.files_move
import com.drdisagree.teledrive.resources.files_unhide
import com.drdisagree.teledrive.resources.info_details
import com.drdisagree.teledrive.resources.preview_remove_favorites
import com.drdisagree.teledrive.resources.preview_unarchive
import com.drdisagree.teledrive.resources.search_open_folder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun folderMenuActions(
    folder: DriveFolder,
    menu: FolderMenu,
    onDialog: (FolderDialogKind) -> Unit,
    onOpenParent: ((String) -> Unit)? = null
): List<MenuAction> {
    val parentId = folder.parentId

    return listOfNotNull(
        if (onOpenParent != null && parentId != null) {
            MenuAction(
                label = stringResource(Res.string.search_open_folder),
                icon = Icons.Filled.FolderOpen
            ) { onOpenParent(parentId) }
        } else {
            null
        },
        MenuAction(
            label = stringResource(Res.string.common_rename),
            icon = Icons.Filled.DriveFileRenameOutline
        ) { onDialog(FolderDialogKind.RENAME) },
        MenuAction(
            label = stringResource(Res.string.files_change_icon),
            icon = Icons.Filled.Palette
        ) { onDialog(FolderDialogKind.ICON) },
        MenuAction(
            label = stringResource(Res.string.files_move),
            icon = Icons.AutoMirrored.Filled.DriveFileMove
        ) { onDialog(FolderDialogKind.MOVE) },
        MenuAction(
            label = stringResource(Res.string.common_storage_actions),
            icon = Icons.Filled.Storage,
            children = listOf(
                MenuAction(
                    label = stringResource(Res.string.common_download),
                    icon = Icons.Filled.Download
                ) { menu.download(folder.id) }
            )
        ),
        MenuAction(
            label = stringResource(Res.string.common_organize),
            icon = Icons.Filled.Tune,
            children = folderOrganizeActions(folder, menu)
        ),
        MenuAction(
            label = stringResource(Res.string.info_details),
            icon = Icons.Outlined.Info
        ) { onDialog(FolderDialogKind.INFO) },
        MenuAction(
            label = stringResource(Res.string.common_move_trash),
            icon = Icons.Filled.DeleteOutline
        ) { onDialog(FolderDialogKind.TRASH) }
    )
}

@Composable
private fun folderOrganizeActions(folder: DriveFolder, menu: FolderMenu): List<MenuAction> = listOf(
    MenuAction(
        label = stringResource(
            if (folder.isFavorite) Res.string.preview_remove_favorites else Res.string.common_add_favorites
        ),
        icon = if (folder.isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline
    ) { menu.change { setFolderFavorite(folder.id, !folder.isFavorite) } },
    MenuAction(
        label = stringResource(
            if (folder.isAvailableOffline) {
                Res.string.common_remove_from_offline
            } else {
                Res.string.common_make_available_offline
            }
        ),
        icon = Icons.Filled.OfflinePin
    ) { menu.setAvailableOffline(folder.id, !folder.isAvailableOffline) },
    MenuAction(
        label = stringResource(if (folder.isHidden) Res.string.files_unhide else Res.string.files_hide),
        icon = if (folder.isHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
    ) { menu.change { setFolderHidden(folder.id, !folder.isHidden) } },
    MenuAction(
        label = stringResource(
            if (folder.isArchived) Res.string.preview_unarchive else Res.string.files_archive
        ),
        icon = if (folder.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive
    ) { menu.change { setFolderArchived(folder.id, !folder.isArchived) } }
)
