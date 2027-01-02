package com.drdisagree.teledrive.presentation.preview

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
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.components.ActionMenu
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.forwardSavedMenuAction
import com.drdisagree.teledrive.presentation.platform.LocalFileRevealer
import com.drdisagree.teledrive.presentation.platform.LocalFileSharer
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
import com.drdisagree.teledrive.resources.files_copy
import com.drdisagree.teledrive.resources.files_hide
import com.drdisagree.teledrive.resources.files_move
import com.drdisagree.teledrive.resources.files_show_in_file_manager
import com.drdisagree.teledrive.resources.files_unhide
import com.drdisagree.teledrive.resources.preview_remove_favorites
import com.drdisagree.teledrive.resources.preview_share_chooser_title
import com.drdisagree.teledrive.resources.preview_unarchive
import java.io.File
import org.jetbrains.compose.resources.stringResource

@Composable
fun PreviewActionMenu(
    expanded: Boolean,
    file: DriveFile,
    viewModel: PreviewViewModel,
    openActions: List<MenuAction>,
    onDismiss: () -> Unit,
    onRename: (DriveFile) -> Unit,
    onMove: (DriveFile) -> Unit,
    onCopy: (DriveFile) -> Unit,
    onTrash: (DriveFile) -> Unit
) {
    val fileSharer = LocalFileSharer.current
    val shareTitle = stringResource(Res.string.preview_share_chooser_title)
    val storage = storageActions(file, viewModel)

    val forwardAction = if (file.hasRemoteCopy && !file.isEncrypted) {
        listOf(forwardSavedMenuAction { viewModel.forwardToSavedMessages(file) })
    } else {
        emptyList()
    }

    val actions = listOf(
        MenuAction(
            label = stringResource(Res.string.common_share),
            icon = Icons.Filled.Share
        ) {
            val path = file.localPath
            if (path == null) {
                viewModel.explainShareNeedsLocalCopy()
            } else {
                fileSharer.share(listOf(path), file.mimeType, shareTitle)
            }
        }
    ) + forwardAction + openActions + listOf(
        MenuAction(
            label = stringResource(Res.string.common_rename),
            icon = Icons.Filled.DriveFileRenameOutline
        ) { onRename(file) },
        MenuAction(
            label = stringResource(Res.string.files_move),
            icon = Icons.AutoMirrored.Filled.DriveFileMove
        ) { onMove(file) },
        MenuAction(
            label = stringResource(Res.string.files_copy),
            icon = Icons.Filled.ContentCopy
        ) { onCopy(file) },
        MenuAction(
            label = stringResource(Res.string.common_storage_actions),
            icon = Icons.Filled.Storage,
            children = storage
        ),
        MenuAction(
            label = stringResource(Res.string.common_organize),
            icon = Icons.Filled.Tune,
            children = organizeActions(file, viewModel)
        ),
        MenuAction(
            label = stringResource(Res.string.common_move_trash),
            icon = Icons.Filled.DeleteOutline
        ) { onTrash(file) }
    )

    ActionMenu(expanded = expanded, onDismissRequest = onDismiss, actions = actions)
}

@Composable
private fun storageActions(file: DriveFile, viewModel: PreviewViewModel): List<MenuAction> {
    val fileRevealer = LocalFileRevealer.current
    val revealPath = file.localPath?.takeIf { path -> remember(path) { File(path).exists() } }

    return buildList {
        if (file.hasRemoteCopy) {
            add(
                MenuAction(
                    label = stringResource(Res.string.common_download),
                    icon = Icons.Filled.Download
                ) { viewModel.download(file) }
            )
        }

        if (!file.hasRemoteCopy) {
            add(
                MenuAction(
                    label = stringResource(Res.string.common_upload),
                    icon = Icons.Filled.Upload
                ) { viewModel.upload(file) }
            )
        }

        if (file.hasRemoteCopy && file.hasLocalCopy) {
            add(
                MenuAction(
                    label = stringResource(Res.string.common_free_space),
                    icon = Icons.Filled.CleaningServices
                ) { viewModel.freeUpSpace(file) }
            )
        }

        if (fileRevealer != null && revealPath != null) {
            add(
                MenuAction(
                    label = stringResource(Res.string.files_show_in_file_manager),
                    icon = Icons.Filled.FolderOpen
                ) { fileRevealer.reveal(revealPath) }
            )
        }
    }
}

@Composable
private fun organizeActions(file: DriveFile, viewModel: PreviewViewModel): List<MenuAction> = listOf(
    MenuAction(
        label = stringResource(
            if (file.isFavorite) Res.string.preview_remove_favorites else Res.string.common_add_favorites
        ),
        icon = if (file.isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline
    ) { viewModel.setFavorite(file, !file.isFavorite) },
    MenuAction(
        label = stringResource(
            if (file.isAvailableOffline) {
                Res.string.common_remove_from_offline
            } else {
                Res.string.common_make_available_offline
            }
        ),
        icon = Icons.Filled.OfflinePin
    ) { viewModel.setAvailableOffline(file, !file.isAvailableOffline) },
    MenuAction(
        label = stringResource(if (file.isHidden) Res.string.files_unhide else Res.string.files_hide),
        icon = if (file.isHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
    ) { viewModel.setHidden(file, !file.isHidden) },
    MenuAction(
        label = stringResource(
            if (file.isArchived) Res.string.preview_unarchive else Res.string.files_archive
        ),
        icon = if (file.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive
    ) { viewModel.setArchived(file, !file.isArchived) }
)
