package com.drdisagree.teledrive.presentation.files.fab

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DriveFolderUpload
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.AppBackHandler
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_add
import com.drdisagree.teledrive.resources.files_add_files
import com.drdisagree.teledrive.resources.files_add_folder
import com.drdisagree.teledrive.resources.note_new
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FilesFabHost(
    state: FilesFabState,
    onFilesScreen: Boolean,
    navigationKey: Any?,
    modifier: Modifier = Modifier
) {
    val bound = state.binding
    var last by remember { mutableStateOf(bound) }
    if (bound != null) last = bound
    val visible = onFilesScreen && bound?.visible == true

    LaunchedEffect(navigationKey) { state.expanded = false }
    LaunchedEffect(visible) { if (!visible) state.expanded = false }
    AppBackHandler(enabled = state.expanded) { state.expanded = false }

    val target = last?.lift ?: 0.dp
    val lift = remember { Animatable(target, Dp.VectorConverter) }
    var settled by remember { mutableStateOf(false) }

    LaunchedEffect(target, visible) {
        if (visible && settled) lift.animateTo(target) else lift.snapTo(target)
        settled = visible
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { state.expanded = false } }
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                )
                .padding(end = FabSpacing, bottom = FabSpacing + lift.value)
        ) {
            FloatingActionButtonMenu(
                expanded = state.expanded,
                button = {
                    IconTooltip(label = stringResource(Res.string.common_add)) {
                        ToggleFloatingActionButton(
                            checked = state.expanded,
                            onCheckedChange = { state.expanded = it }
                        ) {
                            Icon(
                                imageVector = if (state.expanded) Icons.Filled.Close else Icons.Filled.Add,
                                contentDescription = stringResource(Res.string.common_add),
                                tint = if (state.expanded) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }
                }
            ) {
                FloatingActionButtonMenuItem(
                    onClick = {
                        state.expanded = false
                        last?.onAddFiles?.invoke()
                    },
                    icon = { Icon(Icons.Filled.Upload, contentDescription = null) },
                    text = { Text(stringResource(Res.string.files_add_files)) }
                )

                FloatingActionButtonMenuItem(
                    onClick = {
                        state.expanded = false
                        last?.onAddFolder?.invoke()
                    },
                    icon = { Icon(Icons.Filled.DriveFolderUpload, contentDescription = null) },
                    text = { Text(stringResource(Res.string.files_add_folder)) }
                )

                FloatingActionButtonMenuItem(
                    onClick = {
                        state.expanded = false
                        last?.onNewNote?.invoke()
                    },
                    icon = { Icon(Icons.Filled.EditNote, contentDescription = null) },
                    text = { Text(stringResource(Res.string.note_new)) }
                )
            }
        }
    }
}

private val FabSpacing = 16.dp
