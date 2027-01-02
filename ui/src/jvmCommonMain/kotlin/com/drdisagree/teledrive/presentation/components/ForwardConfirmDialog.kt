package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.SavedMessagesForwardController
import com.drdisagree.teledrive.presentation.common.confirmMessageParts
import com.drdisagree.teledrive.presentation.common.resolve
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.forward_action
import com.drdisagree.teledrive.resources.forward_confirm_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun ForwardConfirmDialog(controller: SavedMessagesForwardController) {
    val working by controller.working.collectAsStateWithLifecycle()
    working?.let { BlockingProgressDialog(message = it.resolve()) }

    val confirm by controller.confirm.collectAsStateWithLifecycle()
    confirm?.let { plan ->
        ConfirmDialog(
            title = stringResource(Res.string.forward_confirm_title),
            message = plan.confirmMessageParts().map { it.resolve() }.joinToString("\n"),
            confirmLabel = stringResource(Res.string.forward_action),
            onConfirm = controller::confirm,
            onDismiss = controller::dismiss
        )
    }
}
