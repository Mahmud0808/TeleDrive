package com.drdisagree.teledrive.presentation.channels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_change_picture
import com.drdisagree.teledrive.resources.channels_choose_from_device
import com.drdisagree.teledrive.resources.channels_remove_picture
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_save
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DrivePictureDialog(
    hasPicture: Boolean,
    onPreset: (pixels: IntArray, size: Int) -> Unit,
    onChooseImage: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var iconIndex by remember { mutableStateOf(0) }
    var colorIndex by remember { mutableStateOf(0) }
    val icon = DrivePicturePresets.icons[iconIndex]
    val color = DrivePicturePresets.colors[colorIndex]
    val painter = rememberVectorPainter(icon)

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.channels_change_picture)) },
        text = {
            FocusRingHost {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(PREVIEW_SIZE.dp)
                            .clip(CircleShape)
                            .background(color)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size((PREVIEW_SIZE / 2).dp)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DrivePicturePresets.icons.forEachIndexed { index, option ->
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
                        DrivePicturePresets.colors.forEachIndexed { index, option ->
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
                                        tint = Color.White,
                                        modifier = Modifier.size((SWATCH_SIZE / 2).dp)
                                    )
                                }
                            }
                        }
                    }

                    Column {
                        TextButton(onClick = onChooseImage) {
                            Icon(Icons.Filled.Image, contentDescription = null)
                            Text(
                                stringResource(Res.string.channels_choose_from_device),
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }

                        if (hasPicture) {
                            TextButton(onClick = onRemove) {
                                Icon(Icons.Filled.Delete, contentDescription = null)
                                Text(
                                    stringResource(Res.string.channels_remove_picture),
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = {
                        val size = ChannelPhotoPreparer.SIZE
                        onPreset(DrivePictureRenderer.render(painter, color, size), size)
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(Res.string.common_save))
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

private const val PREVIEW_SIZE = 72
private const val SWATCH_SIZE = 36
