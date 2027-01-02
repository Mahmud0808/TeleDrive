package com.drdisagree.teledrive.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.drdisagree.teledrive.resources.common_upload
import com.drdisagree.teledrive.resources.files_archive
import com.drdisagree.teledrive.resources.files_change_icon
import com.drdisagree.teledrive.resources.files_copy
import com.drdisagree.teledrive.resources.files_hide
import com.drdisagree.teledrive.resources.files_move
import com.drdisagree.teledrive.resources.files_show_in_file_manager
import com.drdisagree.teledrive.resources.files_unhide
import com.drdisagree.teledrive.resources.info_details
import com.drdisagree.teledrive.resources.note_edit_action
import com.drdisagree.teledrive.resources.preview_remove_favorites
import com.drdisagree.teledrive.resources.preview_unarchive
import com.drdisagree.teledrive.resources.search_open_folder
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun itemMenuActions(menu: ItemMenu): List<MenuAction> =
    buildActions(if (LocalCanEdit.current) menu else menu.withoutEditing())

@Composable
private fun buildActions(menu: ItemMenu): List<MenuAction> = buildList {
    action(Res.string.common_share, Icons.Filled.Share, menu.share)?.let(::add)
    addAll(menu.openWith)
    action(Res.string.search_open_folder, Icons.Filled.FolderOpen, menu.openFolder)?.let(::add)
    menu.openInTelegram?.let(::add)

    action(Res.string.common_rename, Icons.Filled.DriveFileRenameOutline, menu.rename)?.let(::add)
    action(Res.string.files_change_icon, Icons.Filled.Palette, menu.changeIcon)?.let(::add)
    action(Res.string.files_move, Icons.AutoMirrored.Filled.DriveFileMove, menu.move)?.let(::add)
    action(Res.string.files_copy, Icons.Filled.ContentCopy, menu.copy)?.let(::add)

    group(Res.string.common_storage_actions, Icons.Filled.Storage, storageActions(menu))?.let(::add)
    group(Res.string.common_organize, Icons.Filled.Tune, organizeActions(menu))?.let(::add)

    action(Res.string.note_edit_action, Icons.Filled.EditNote, menu.editNote)?.let(::add)
    action(Res.string.info_details, Icons.Outlined.Info, menu.details)?.let(::add)
    action(Res.string.common_move_trash, Icons.Filled.DeleteOutline, menu.trash)?.let(::add)
}

@Composable
private fun storageActions(menu: ItemMenu): List<MenuAction> = listOfNotNull(
    action(Res.string.common_download, Icons.Filled.Download, menu.download),
    action(Res.string.common_upload, Icons.Filled.Upload, menu.upload),
    action(Res.string.common_free_space, Icons.Filled.CleaningServices, menu.freeUpSpace),
    action(Res.string.files_show_in_file_manager, Icons.Filled.FolderOpen, menu.reveal)
)

@Composable
private fun organizeActions(menu: ItemMenu): List<MenuAction> = listOfNotNull(
    menu.favorite?.let { favorite ->
        if (favorite.on) {
            action(Res.string.preview_remove_favorites, Icons.Filled.Star, favorite::flip)
        } else {
            action(Res.string.common_add_favorites, Icons.Filled.StarOutline, favorite::flip)
        }
    },
    menu.offline?.let { offline ->
        action(
            if (offline.on) Res.string.common_remove_from_offline else Res.string.common_make_available_offline,
            Icons.Filled.OfflinePin,
            offline::flip
        )
    },
    menu.hidden?.let { hidden ->
        if (hidden.on) {
            action(Res.string.files_unhide, Icons.Filled.Visibility, hidden::flip)
        } else {
            action(Res.string.files_hide, Icons.Filled.VisibilityOff, hidden::flip)
        }
    },
    menu.archived?.let { archived ->
        if (archived.on) {
            action(Res.string.preview_unarchive, Icons.Filled.Unarchive, archived::flip)
        } else {
            action(Res.string.files_archive, Icons.Filled.Archive, archived::flip)
        }
    }
)

@Composable
private fun action(label: StringResource, icon: ImageVector, onClick: (() -> Unit)?): MenuAction? =
    onClick?.let { MenuAction(label = stringResource(label), icon = icon, onClick = it) }

@Composable
private fun group(label: StringResource, icon: ImageVector, children: List<MenuAction>): MenuAction? =
    children.takeIf { it.isNotEmpty() }
        ?.let { MenuAction(label = stringResource(label), icon = icon, children = it) }
