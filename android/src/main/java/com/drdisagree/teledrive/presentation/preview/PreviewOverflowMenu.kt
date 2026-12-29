package com.drdisagree.teledrive.presentation.preview

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.drdisagree.teledrive.core.media.StreamingService
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.common.openWith
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.platform.LocalImageClipboard
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_copy_image
import com.drdisagree.teledrive.resources.preview_copy_image_failed
import com.drdisagree.teledrive.resources.preview_image_copied
import com.drdisagree.teledrive.resources.preview_no_player_app
import com.drdisagree.teledrive.resources.preview_open_with
import com.drdisagree.teledrive.resources.preview_play_in_another_app
import com.drdisagree.teledrive.resources.preview_stream_failed
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PreviewOverflowMenu(
    expanded: Boolean,
    file: DriveFile,
    viewModel: PreviewViewModel,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onRename: (DriveFile) -> Unit,
    onMove: (DriveFile) -> Unit,
    onCopy: (DriveFile) -> Unit,
    onTrash: (DriveFile) -> Unit
) {
    val playable = file.category == FileCategory.VIDEO || file.category == FileCategory.AUDIO

    PreviewActionMenu(
        expanded = expanded,
        file = file,
        viewModel = viewModel,
        openActions = listOfNotNull(
            if (playable) playAction(file, viewModel, scope) else openWithAction(file, viewModel),
            copyImageAction(file, viewModel, scope)
        ),
        onDismiss = onDismiss,
        onRename = onRename,
        onMove = onMove,
        onCopy = onCopy,
        onTrash = onTrash
    )
}

@Composable
private fun playAction(
    file: DriveFile,
    viewModel: PreviewViewModel,
    scope: CoroutineScope
): MenuAction {
    val context = LocalContext.current
    val noPlayerMessage = stringResource(Res.string.preview_no_player_app)
    val streamFailedMessage = stringResource(Res.string.preview_stream_failed)

    return MenuAction(
        label = stringResource(Res.string.preview_play_in_another_app),
        icon = Icons.Filled.PlayCircleOutline
    ) {
        scope.launch {
            when (playInAnotherApp(context, file, viewModel)) {
                PlayFailure.NO_APP -> showToast(context, noPlayerMessage)
                PlayFailure.NO_STREAM -> showToast(context, streamFailedMessage)
                null -> Unit
            }
        }
    }
}

@Composable
private fun openWithAction(file: DriveFile, viewModel: PreviewViewModel): MenuAction? {
    val context = LocalContext.current
    val title = stringResource(Res.string.preview_open_with)

    return viewModel.openablePath(file)?.let { path ->
        MenuAction(label = title, icon = Icons.AutoMirrored.Filled.OpenInNew) {
            openWith(context, path, file.mimeType, title)
        }
    }
}

@Composable
private fun copyImageAction(
    file: DriveFile,
    viewModel: PreviewViewModel,
    scope: CoroutineScope
): MenuAction? {
    val context = LocalContext.current
    val clipboard = LocalImageClipboard.current
    val copiedMessage = stringResource(Res.string.preview_image_copied)
    val failedMessage = stringResource(Res.string.preview_copy_image_failed)
    val label = stringResource(Res.string.preview_copy_image)

    return viewModel.copyableImagePath(file)?.let { path ->
        MenuAction(label = label, icon = Icons.Filled.Image) {
            scope.launch {
                val copied = clipboard.copy(path, file.mimeType)

                when {
                    !copied -> showToast(context, failedMessage)
                    !clipboard.confirmsCopy -> showToast(context, copiedMessage)
                }
            }
        }
    }
}

private fun showToast(context: Context, message: String) =
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

private suspend fun playInAnotherApp(
    context: Context,
    file: DriveFile,
    viewModel: PreviewViewModel
): PlayFailure? {
    val local = file.localPath?.let(::File)?.takeIf { it.isFile }
    val uri = if (local != null) {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", local)
    } else {
        val url = viewModel.externalStreamUrl(file) ?: return PlayFailure.NO_STREAM
        StreamingService.start(context, file.name)
        Uri.parse(url)
    }

    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, file.mimeType.ifBlank { "video/*" })
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    return try {
        context.startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        PlayFailure.NO_APP
    }
}
