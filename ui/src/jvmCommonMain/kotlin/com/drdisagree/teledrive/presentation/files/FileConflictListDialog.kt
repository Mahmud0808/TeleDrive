package com.drdisagree.teledrive.presentation.files

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_upload
import com.drdisagree.teledrive.resources.files_file_keep_both
import com.drdisagree.teledrive.resources.files_file_replace
import com.drdisagree.teledrive.resources.files_file_skip
import com.drdisagree.teledrive.resources.files_files_exist_message
import com.drdisagree.teledrive.resources.files_files_exist_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FileConflictListDialog(
    conflict: FileConflict,
    onConfirm: (List<FileConflictChoice>) -> Unit,
    onDismiss: () -> Unit
) {
    val choices = remember(conflict) {
        mutableStateListOf<FileConflictChoice>().apply {
            repeat(conflict.pending.size) { add(FileConflictChoice.KEEP_BOTH) }
        }
    }
    val labels = mapOf(
        FileConflictChoice.REPLACE to stringResource(Res.string.files_file_replace),
        FileConflictChoice.KEEP_BOTH to stringResource(Res.string.files_file_keep_both),
        FileConflictChoice.SKIP to stringResource(Res.string.files_file_skip)
    )

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.files_files_exist_title)) },
        text = {
            FocusRingHost {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.files_files_exist_message))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.heightIn(max = LIST_MAX_HEIGHT.dp)
                    ) {
                        itemsIndexed(conflict.pending) { index, pending ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = pending.file.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.MiddleEllipsis
                                )
                                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                    FileConflictChoice.entries.forEachIndexed { position, choice ->
                                        SegmentedButton(
                                            selected = choices[index] == choice,
                                            onClick = { choices[index] = choice },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                position,
                                                FileConflictChoice.entries.size
                                            ),
                                            icon = {},
                                            label = {
                                                Text(
                                                    labels.getValue(choice),
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(onClick = { onConfirm(choices.toList()) }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.common_upload))
                }
            }
        },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        }
    )
}

private const val LIST_MAX_HEIGHT = 320
