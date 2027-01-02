package com.drdisagree.teledrive.presentation.files

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.FolderIconDialog
import com.drdisagree.teledrive.presentation.components.FolderInfoSheet
import com.drdisagree.teledrive.presentation.components.RenameDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_confirm_trash_count_title
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_restore_trash_emptied
import com.drdisagree.teledrive.resources.files_move_here
import com.drdisagree.teledrive.resources.files_move_to
import com.drdisagree.teledrive.resources.files_rename_folder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FolderMenuDialogs(
    target: FolderDialogTarget?,
    menu: FolderMenu,
    loadChildren: suspend (String?) -> List<DriveFolder>,
    searchFolders: suspend (String) -> List<List<DriveFolder>>,
    createFolder: suspend (String?, String) -> Boolean,
    onDismiss: () -> Unit
) {
    val folder = target?.folder ?: return

    when (target.kind) {
        FolderDialogKind.RENAME -> RenameDialog(
            title = stringResource(Res.string.files_rename_folder),
            initialValue = folder.name,
            confirmLabel = stringResource(Res.string.common_rename),
            onConfirm = { name ->
                onDismiss()
                menu.rename(folder.id, name)
            },
            onDismiss = onDismiss
        )

        FolderDialogKind.ICON -> FolderIconDialog(
            current = folder.icon,
            onSave = { icon ->
                onDismiss()
                menu.change { setFolderIcon(folder.id, icon) }
            },
            onDismiss = onDismiss
        )

        FolderDialogKind.MOVE -> FolderPickerHost(
            title = stringResource(Res.string.files_move_to),
            confirmLabel = stringResource(Res.string.files_move_here),
            loadChildren = loadChildren,
            searchFolders = searchFolders,
            createFolder = createFolder,
            onConfirm = { targetFolderId ->
                onDismiss()
                menu.move(folder.id, targetFolderId)
            },
            onDismiss = onDismiss,
            excludedFolderIds = setOf(folder.id)
        )

        FolderDialogKind.INFO -> FolderInfoSheet(folder = folder, onDismiss = onDismiss)

        FolderDialogKind.TRASH -> ConfirmDialog(
            title = stringResource(Res.string.common_confirm_trash_count_title, 1),
            message = stringResource(Res.string.common_restore_trash_emptied),
            confirmLabel = stringResource(Res.string.common_move_trash),
            destructive = true,
            onConfirm = {
                onDismiss()
                menu.trash(folder.id)
            },
            onDismiss = onDismiss
        )
    }
}
