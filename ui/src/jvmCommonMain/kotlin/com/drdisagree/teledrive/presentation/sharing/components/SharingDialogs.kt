package com.drdisagree.teledrive.presentation.sharing.components

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.sharing_allow_editing
import com.drdisagree.teledrive.resources.sharing_edit_message
import com.drdisagree.teledrive.resources.sharing_edit_title
import com.drdisagree.teledrive.resources.sharing_remove_access
import com.drdisagree.teledrive.resources.sharing_remove_message
import com.drdisagree.teledrive.resources.sharing_remove_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SharingDialogs(
    removeTarget: DriveMember?,
    editorTarget: DriveMember?,
    onRemove: (DriveMember) -> Unit,
    onAllowEditing: (DriveMember) -> Unit,
    onDismiss: () -> Unit
) {
    removeTarget?.let { member ->
        ConfirmDialog(
            title = stringResource(Res.string.sharing_remove_title, member.name),
            message = stringResource(Res.string.sharing_remove_message),
            confirmLabel = stringResource(Res.string.sharing_remove_access),
            destructive = true,
            onConfirm = { onRemove(member) },
            onDismiss = onDismiss
        )
    }

    editorTarget?.let { member ->
        ConfirmDialog(
            title = stringResource(Res.string.sharing_edit_title, member.name),
            message = stringResource(Res.string.sharing_edit_message),
            confirmLabel = stringResource(Res.string.sharing_allow_editing),
            onConfirm = { onAllowEditing(member) },
            onDismiss = onDismiss
        )
    }
}
