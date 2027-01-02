package com.drdisagree.teledrive.presentation.preview

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.common.TelegramMessageLink
import com.drdisagree.teledrive.presentation.components.ActionMenu
import com.drdisagree.teledrive.presentation.components.ItemMenu
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.MenuToggle
import com.drdisagree.teledrive.presentation.components.itemMenuActions
import com.drdisagree.teledrive.presentation.components.openInTelegramAction
import com.drdisagree.teledrive.presentation.components.revealFile
import com.drdisagree.teledrive.presentation.platform.LocalFileSharer
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_share_chooser_title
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
    val actions = itemMenuActions(
        ItemMenu(
            share = {
                val path = file.localPath
                if (path == null) {
                    viewModel.explainShareNeedsLocalCopy()
                } else {
                    fileSharer.share(listOf(path), file.mimeType, shareTitle)
                }
            },
            openWith = openActions,
            openInTelegram = openInTelegramAction(TelegramMessageLink.of(file)),
            rename = { onRename(file) },
            move = { onMove(file) },
            copy = { onCopy(file) },
            download = if (file.hasRemoteCopy) ({ viewModel.download(file) }) else null,
            upload = if (file.hasRemoteCopy) null else ({ viewModel.upload(file) }),
            freeUpSpace = if (file.hasRemoteCopy && file.hasLocalCopy) {
                { viewModel.freeUpSpace(file) }
            } else {
                null
            },
            reveal = revealFile(file.localPath),
            favorite = MenuToggle(file.isFavorite) { viewModel.setFavorite(file, it) },
            offline = MenuToggle(file.isAvailableOffline) { viewModel.setAvailableOffline(file, it) },
            hidden = MenuToggle(file.isHidden) { viewModel.setHidden(file, it) },
            archived = MenuToggle(file.isArchived) { viewModel.setArchived(file, it) },
            trash = { onTrash(file) }
        )
    )

    ActionMenu(expanded = expanded, onDismissRequest = onDismiss, actions = actions)
}
