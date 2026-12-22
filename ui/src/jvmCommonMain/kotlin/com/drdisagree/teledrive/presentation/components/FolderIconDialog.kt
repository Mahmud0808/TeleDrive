package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_save
import com.drdisagree.teledrive.resources.files_change_icon
import com.drdisagree.teledrive.resources.files_default_icon
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FolderIconDialog(
    current: String?,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val initial = remember(current) { FolderIcons.indicesOf(current) }
    var iconIndex by remember { mutableIntStateOf(initial?.first ?: 0) }
    var colorIndex by remember { mutableStateOf(initial?.second) }
    val color = colorIndex?.let { FolderIcons.colors[it] } ?: MaterialTheme.colorScheme.primary
    val swatches = listOf<Int?>(null) + FolderIcons.colors.indices

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.files_change_icon)) },
        text = {
            FocusRingHost {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Icon(
                        imageVector = FolderIcons.icons[iconIndex].second,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(PREVIEW_SIZE.dp)
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FolderIcons.icons.forEachIndexed { index, (_, option) ->
                            FilledTonalIconToggleButton(
                                checked = index == iconIndex,
                                onCheckedChange = { iconIndex = index }
                            ) {
                                Icon(option, contentDescription = null)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        swatches.forEach { index ->
                            val option = index?.let { FolderIcons.colors[it] }
                                ?: MaterialTheme.colorScheme.primary
                            val selected = index == colorIndex

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(SWATCH_SIZE.dp)
                                    .clip(CircleShape)
                                    .background(option)
                                    .border(
                                        width = 2.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            Color.Transparent
                                        },
                                        shape = CircleShape
                                    )
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = { colorIndex = index }
                                    )
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (index == null) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.size((SWATCH_SIZE / 2).dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = { onSave(FolderIcons.keyOf(iconIndex, colorIndex)) },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(Res.string.common_save))
                }
            }
        },
        dismissButton = {
            FocusRingHost {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (current != null) {
                        TextButton(onClick = { onSave(null) }, shapes = ButtonDefaults.shapes()) {
                            Text(stringResource(Res.string.files_default_icon))
                        }
                    }

                    OutlinedButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.common_cancel))
                    }
                }
            }
        }
    )
}

private const val PREVIEW_SIZE = 64
private const val SWATCH_SIZE = 36
