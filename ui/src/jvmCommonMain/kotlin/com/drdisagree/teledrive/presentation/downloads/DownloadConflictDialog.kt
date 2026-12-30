package com.drdisagree.teledrive.presentation.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.files_download_exists_message
import com.drdisagree.teledrive.resources.files_file_keep_both
import com.drdisagree.teledrive.resources.files_file_replace
import com.drdisagree.teledrive.resources.files_files_exist_title
import com.drdisagree.teledrive.resources.files_folder_exists_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadConflictDialog(prompt: DownloadPrompt) {
    val conflict by prompt.conflict.collectAsStateWithLifecycle()
    val names = conflict?.names ?: return

    GlassAlertDialog(
        onDismissRequest = prompt::cancel,
        title = {
            Text(
                names.singleOrNull()?.let { stringResource(Res.string.files_folder_exists_title, it) }
                    ?: stringResource(Res.string.files_files_exist_title)
            )
        },
        text = {
            FocusRingHost { Text(stringResource(Res.string.files_download_exists_message)) }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = prompt::replace,
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.files_file_replace)) }
            }
        },
        dismissButton = {
            FocusRingHost {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = prompt::cancel,
                        shapes = ButtonDefaults.shapes()
                    ) { Text(stringResource(Res.string.common_cancel)) }
                    OutlinedButton(
                        onClick = prompt::keepBoth,
                        shapes = ButtonDefaults.shapes()
                    ) { Text(stringResource(Res.string.files_file_keep_both)) }
                }
            }
        }
    )
}
