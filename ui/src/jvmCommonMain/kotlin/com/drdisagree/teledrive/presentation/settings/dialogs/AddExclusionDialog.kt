package com.drdisagree.teledrive.presentation.settings.dialogs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.ExclusionType
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.presentation.platform.LocalFilePicker
import com.drdisagree.teledrive.presentation.platform.LocalFolderPicker
import com.drdisagree.teledrive.presentation.platform.PickResult
import com.drdisagree.teledrive.presentation.settings.labelFor
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.exclusions_change_file
import com.drdisagree.teledrive.resources.exclusions_change_folder
import com.drdisagree.teledrive.resources.exclusions_choose_file
import com.drdisagree.teledrive.resources.exclusions_choose_folder
import com.drdisagree.teledrive.resources.exclusions_size_in_mb
import com.drdisagree.teledrive.resources.settings_add
import com.drdisagree.teledrive.resources.settings_add_exclusion
import com.drdisagree.teledrive.resources.settings_item_lives_app_cloud
import com.drdisagree.teledrive.resources.settings_skips_every_file_folder
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AddExclusionDialog(
    onAdd: (ExclusionType, String) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(ExclusionType.FOLDER_PATH) }
    var value by remember { mutableStateOf("") }
    var pickerError by remember { mutableStateOf(false) }

    val folderPicker = LocalFolderPicker.current
    val filePicker = LocalFilePicker.current

    val onPick: (PickResult) -> Unit = { result ->
        pickerError = result is PickResult.Unreadable
        if (result is PickResult.Picked) value = result.path
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_add_exclusion)) },
        text = {
            FocusRingHost {
                Column {
                    Column {
                        val chipsScroll = rememberScrollState()

                        Row(
                            modifier = Modifier.horizontalScroll(chipsScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ExclusionType.FOLDER_PATH,
                                ExclusionType.FILE_PATH,
                                ExclusionType.HIDDEN,
                                ExclusionType.EXTENSION,
                                ExclusionType.MIME_TYPE,
                                ExclusionType.PATH_PATTERN,
                                ExclusionType.MAX_SIZE
                            ).forEach { option ->
                                FilterChip(
                                    selected = type == option,
                                    onClick = {
                                        if (type != option) {
                                            value = ""
                                            pickerError = false
                                        }

                                        type = option
                                    },
                                    label = { Text(labelFor(option)) }
                                )
                            }
                        }

                        HorizontalScrollbar(chipsScroll)
                    }

                    if (type == ExclusionType.HIDDEN) {
                        Text(
                            text = stringResource(Res.string.settings_skips_every_file_folder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    } else if (type == ExclusionType.FILE_PATH || type == ExclusionType.FOLDER_PATH) {
                        val isFile = type == ExclusionType.FILE_PATH

                        FilledTonalButton(
                            onClick = {
                                pickerError = false
                                if (isFile) {
                                    filePicker.pick(onPick)
                                } else {
                                    folderPicker.pick(onPick)
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.padding(top = 12.dp)
                        ) {
                            Icon(
                                if (isFile) Icons.AutoMirrored.Filled.InsertDriveFile else Icons.Filled.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when {
                                    value.isNotEmpty() && isFile -> stringResource(Res.string.exclusions_change_file)
                                    value.isNotEmpty() -> stringResource(Res.string.exclusions_change_folder)
                                    isFile -> stringResource(Res.string.exclusions_choose_file)
                                    else -> stringResource(Res.string.exclusions_choose_folder)
                                }
                            )
                        }

                        if (value.isNotEmpty()) {
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        if (pickerError) {
                            Text(
                                text = stringResource(Res.string.settings_item_lives_app_cloud),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    } else {
                        val sizeInput = type == ExclusionType.MAX_SIZE

                        OutlinedTextField(
                            value = value,
                            onValueChange = { input ->
                                if (!sizeInput) {
                                    value = input
                                } else if (input.length <= MAX_SIZE_DIGITS && input.all(Char::isDigit)) {
                                    value = input
                                }
                            },
                            label = { Text(hintFor(type)) },
                            keyboardOptions = if (sizeInput) {
                                KeyboardOptions(keyboardType = KeyboardType.Number)
                            } else {
                                KeyboardOptions.Default
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp).dpadExit()
                        )
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = {
                        onAdd(
                            type,
                            when (type) {
                                ExclusionType.HIDDEN -> "."
                                ExclusionType.MAX_SIZE -> (value.toLong() * BYTES_PER_MB).toString()
                                else -> value.trim()
                            }
                        )
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = when (type) {
                        ExclusionType.HIDDEN -> true
                        ExclusionType.MAX_SIZE -> (value.toLongOrNull() ?: 0) > 0
                        else -> value.isNotBlank()
                    }
                ) { Text(stringResource(Res.string.settings_add)) }
            }
        },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.common_cancel)) }
            }
        }
    )
}

@Composable
private fun hintFor(type: ExclusionType): String = when (type) {
    ExclusionType.FILE_PATH -> "/storage/emulated/0/…/file.jpg"
    ExclusionType.FOLDER_PATH -> "/storage/emulated/0/WhatsApp"
    ExclusionType.EXTENSION -> "tmp"
    ExclusionType.MIME_TYPE -> "video/"
    ExclusionType.PATH_PATTERN -> "**/Screenshots/**"
    ExclusionType.MAX_SIZE -> stringResource(Res.string.exclusions_size_in_mb)
    ExclusionType.HIDDEN -> ""
}

private const val MAX_SIZE_DIGITS = 7
private const val BYTES_PER_MB = 1024L * 1024
