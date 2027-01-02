package com.drdisagree.teledrive.presentation.preview

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.files.FolderPickerHost
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_copy_here
import com.drdisagree.teledrive.resources.files_copy_to
import com.drdisagree.teledrive.resources.files_move_here
import com.drdisagree.teledrive.resources.files_move_to
import org.jetbrains.compose.resources.stringResource

@Composable
fun PreviewFolderPicker(
    file: DriveFile,
    moving: Boolean,
    viewModel: PreviewViewModel,
    onDismiss: () -> Unit
) {
    FolderPickerHost(
        title = stringResource(if (moving) Res.string.files_move_to else Res.string.files_copy_to),
        confirmLabel = stringResource(
            if (moving) Res.string.files_move_here else Res.string.files_copy_here
        ),
        loadChildren = viewModel::childFolders,
        searchFolders = viewModel::findFolders,
        createFolder = viewModel::createFolderIn,
        onConfirm = { target ->
            onDismiss()
            if (moving) viewModel.move(file, target) else viewModel.copy(file, target)
        },
        onDismiss = onDismiss
    )
}
