package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_create
import com.drdisagree.teledrive.resources.common_folder_name
import com.drdisagree.teledrive.resources.common_no_subfolders
import com.drdisagree.teledrive.resources.common_one_level
import com.drdisagree.teledrive.resources.files_new_folder
import com.drdisagree.teledrive.resources.picker_folder_create_failed
import com.drdisagree.teledrive.resources.picker_folder_unreadable
import com.drdisagree.teledrive.resources.picker_folder_unreadable_hint
import com.drdisagree.teledrive.resources.picker_internal_storage
import com.drdisagree.teledrive.resources.picker_select_this_folder
import com.drdisagree.teledrive.resources.picker_title_select_folder
import com.drdisagree.teledrive.resources.picker_use_saf
import java.io.File
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FileSystemFolderPickerDialog(
    rootPath: String,
    listSubfolders: suspend (String) -> FolderListResult,
    createSubfolder: (suspend (parentPath: String, name: String) -> Boolean)? = null,
    onUseSaf: (() -> Unit)? = null,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var currentPath by remember { mutableStateOf(rootPath) }
    var resultState by remember {
        mutableStateOf<FolderListResult>(
            FolderListResult.Success(
                emptyList()
            )
        )
    }
    var loading by remember { mutableStateOf(true) }
    var naming by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(currentPath, listSubfolders) {
        loading = true
        resultState = listSubfolders(currentPath)
        loading = false
    }

    val parentPath = remember(currentPath, rootPath) {
        val trimmed = currentPath.trimEnd('/')
        val rootTrimmed = rootPath.trimEnd('/')

        if (trimmed.isEmpty() || trimmed == rootTrimmed) null
        else {
            val idx = trimmed.lastIndexOf('/')
            if (idx <= 0) "/" else trimmed.substring(0, idx)
        }
    }

    val quickChips = remember(rootPath) {
        val base = rootPath.trimEnd('/')
        val candidates = listOf(
            QuickFolderChip(label = "", path = base, isHome = true),
            QuickFolderChip(label = "Download", path = "$base/Download"),
            QuickFolderChip(label = "Documents", path = "$base/Documents"),
            QuickFolderChip(label = "DCIM", path = "$base/DCIM"),
            QuickFolderChip(label = "Pictures", path = "$base/Pictures")
        )

        candidates.filter { it.isHome || File(it.path).exists() }
    }

    val maxHeight = pickerDialogMaxHeight()
    val roomy = maxHeight >= ROOMY_PICKER_HEIGHT

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .heightIn(max = maxHeight)
            .backspaceUp(parentPath?.let { path -> { currentPath = path } }),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (parentPath != null) {
                    IconTooltip(label = stringResource(Res.string.common_one_level)) {
                        IconButton(onClick = { currentPath = parentPath }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.common_one_level)
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                }

                Text(
                    stringResource(Res.string.picker_title_select_folder),
                    modifier = Modifier.weight(1f)
                )

                if (createSubfolder != null && resultState is FolderListResult.Success) {
                    IconTooltip(label = stringResource(Res.string.files_new_folder)) {
                        IconButton(onClick = { naming = true }) {
                            Icon(
                                Icons.Filled.CreateNewFolder,
                                contentDescription = stringResource(Res.string.files_new_folder)
                            )
                        }
                    }
                }
            }
        },
        text = {
            FocusRingHost {
                Column {
                    if (quickChips.isNotEmpty()) {
                        Column {
                            val chipsScroll = rememberScrollState()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalFadingEdges(chipsScroll)
                                    .horizontalScroll(chipsScroll)
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickChips.forEach { chip ->
                                    FilterChip(
                                        selected = currentPath == chip.path,
                                        onClick = { currentPath = chip.path },
                                        label = {
                                            Text(
                                                if (chip.isHome) stringResource(Res.string.picker_internal_storage)
                                                else chip.label
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = when {
                                                    chip.isHome -> Icons.Filled.Home
                                                    chip.label == "Download" -> Icons.Filled.SystemUpdateAlt
                                                    else -> Icons.Filled.Folder
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }

                            HorizontalScrollbar(chipsScroll)
                        }
                    }

                    Text(
                        text = currentPath,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = MIN_PICKER_LIST_HEIGHT)
                    ) {
                        when (val res = resultState) {
                            is FolderListResult.Unreadable -> {
                                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(Res.string.picker_folder_unreadable),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }

                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(Res.string.picker_folder_unreadable_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            is FolderListResult.Success -> {
                                val subfolders = res.items

                                if (subfolders.isEmpty() && !loading) {
                                    Text(
                                        text = stringResource(Res.string.common_no_subfolders),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                } else {
                                    val listState = remember(currentPath) { LazyListState() }
                                    val keyboard = rememberKeyboardCollection(listState)

                                    Box {
                                        LazyColumn(
                                            state = listState,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .keyboardCollection(keyboard, subfolders.size)
                                        ) {
                                            itemsIndexed(subfolders, key = { _, it -> it.path }) { index, item ->
                                                Row(
                                                    modifier = Modifier
                                                        .keyboardCollectionItem(keyboard, index)
                                                        .fillMaxWidth()
                                                        .clickable(role = Role.Button) {
                                                            currentPath = item.path
                                                        }
                                                        .padding(vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Folder,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    Text(
                                                        text = item.name,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        VerticalScrollbar(listState)

                                        ScrollEdgeFade(
                                            visible = listState.canScrollBackward,
                                            top = true,
                                            modifier = Modifier.align(Alignment.TopCenter)
                                        )

                                        ScrollEdgeFade(
                                            visible = listState.canScrollForward,
                                            top = false,
                                            modifier = Modifier.align(Alignment.BottomCenter)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (onUseSaf != null && (roomy || resultState is FolderListResult.Unreadable)) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = onUseSaf,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(stringResource(Res.string.picker_use_saf))
                        }
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = { onConfirm(currentPath) },
                    enabled = resultState is FolderListResult.Success,
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.picker_select_this_folder)) }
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

    if (naming && createSubfolder != null) {
        var name by remember { mutableStateOf("") }
        var createError by remember { mutableStateOf(false) }

        GlassAlertDialog(
            onDismissRequest = { naming = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(stringResource(Res.string.files_new_folder)) },
            text = {
                FocusRingHost {
                    Column {
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                createError = false
                            },
                            label = { Text(stringResource(Res.string.common_folder_name)) },
                            isError = createError,
                            supportingText = if (createError) {
                                { Text(stringResource(Res.string.picker_folder_create_failed)) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().dpadExit()
                        )
                    }
                }
            },
            confirmButton = {
                FocusRingHost {
                    Button(
                        onClick = {
                            scope.launch {
                                val ok = createSubfolder(currentPath, name.trim())
                                if (ok) {
                                    resultState = listSubfolders(currentPath)
                                    naming = false
                                } else {
                                    createError = true
                                }
                            }
                        },
                        enabled = name.isNotBlank(),
                        shapes = ButtonDefaults.shapes()
                    ) { Text(stringResource(Res.string.common_create)) }
                }
            },
            dismissButton = {
                FocusRingHost {
                    OutlinedButton(
                        onClick = { naming = false },
                        shapes = ButtonDefaults.shapes()
                    ) { Text(stringResource(Res.string.common_cancel)) }
                }
            }
        )
    }
}

@Composable
private fun ScrollEdgeFade(
    visible: Boolean,
    top: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val container = MaterialTheme.colorScheme.surfaceContainerHigh
        val colors = if (top) {
            listOf(container, Color.Transparent)
        } else {
            listOf(Color.Transparent, container)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(Brush.verticalGradient(colors))
        )
    }
}
