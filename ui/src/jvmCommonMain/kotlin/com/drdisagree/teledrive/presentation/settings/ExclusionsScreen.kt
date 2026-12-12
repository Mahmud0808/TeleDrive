package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.domain.model.Exclusion
import com.drdisagree.teledrive.domain.model.ExclusionType
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.components.CollectionShortcuts
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.keyboardCollection
import com.drdisagree.teledrive.presentation.components.keyboardCollectionItem
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberKeyboardCollection
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.platform.LocalFilePicker
import com.drdisagree.teledrive.presentation.platform.LocalFolderPicker
import com.drdisagree.teledrive.presentation.platform.PickResult
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.exclusions_change_file
import com.drdisagree.teledrive.resources.exclusions_change_folder
import com.drdisagree.teledrive.resources.exclusions_choose_file
import com.drdisagree.teledrive.resources.exclusions_choose_folder
import com.drdisagree.teledrive.resources.exclusions_dot_names
import com.drdisagree.teledrive.resources.exclusions_size_in_bytes
import com.drdisagree.teledrive.resources.exclusions_type_extension
import com.drdisagree.teledrive.resources.exclusions_type_file
import com.drdisagree.teledrive.resources.exclusions_type_folder
import com.drdisagree.teledrive.resources.exclusions_type_hidden
import com.drdisagree.teledrive.resources.exclusions_type_max_size
import com.drdisagree.teledrive.resources.exclusions_type_mime
import com.drdisagree.teledrive.resources.exclusions_type_pattern
import com.drdisagree.teledrive.resources.settings_add
import com.drdisagree.teledrive.resources.settings_add_exclusion
import com.drdisagree.teledrive.resources.settings_excluded_files_folders_skipped
import com.drdisagree.teledrive.resources.settings_exclusion_remove_message
import com.drdisagree.teledrive.resources.settings_exclusions
import com.drdisagree.teledrive.resources.settings_item_lives_app_cloud
import com.drdisagree.teledrive.resources.settings_no_exclusions
import com.drdisagree.teledrive.resources.settings_remove
import com.drdisagree.teledrive.resources.settings_remove_exclusion
import com.drdisagree.teledrive.resources.settings_skips_every_file_folder
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExclusionsScreen(
    onBack: () -> Unit,
    viewModel: ExclusionsViewModel = koinViewModel()
) {
    val exclusions by viewModel.exclusions.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var exclusionToRemove by remember { mutableStateOf<Exclusion?>(null) }

    exclusionToRemove?.let { exclusion ->
        ConfirmDialog(
            title = stringResource(Res.string.settings_remove_exclusion),
            message = stringResource(Res.string.settings_exclusion_remove_message, exclusion.value),
            confirmLabel = stringResource(Res.string.settings_remove),
            destructive = true,
            onConfirm = {
                exclusionToRemove = null
                viewModel.remove(exclusion.id)
            },
            onDismiss = { exclusionToRemove = null }
        )
    }

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(Res.string.settings_exclusions)) }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.common_back)
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = stringResource(Res.string.settings_add_exclusion)
                )
            }
        }
    ) { padding ->
        if (exclusions.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Block,
                title = stringResource(Res.string.settings_no_exclusions),
                description = stringResource(Res.string.settings_excluded_files_folders_skipped),
                modifier = Modifier.padding(padding)
            )
            return@GlassScaffold
        }
        val keyboard = rememberKeyboardCollection(listState)
        val shortcuts = CollectionShortcuts(
            onToggleSelect = { index ->
                exclusions.getOrNull(index)?.let { viewModel.setEnabled(it.id, !it.enabled) }
            },
            onDelete = { index -> exclusions.getOrNull(index)?.let { exclusionToRemove = it } },
            onBack = onBack
        )
        Box {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .keyboardCollection(keyboard, exclusions.size, shortcuts),
                contentPadding = padding.add(top = 8.dp, bottom = 96.dp)
            ) {
                itemsIndexed(exclusions, key = { _, it -> it.id }) { index, exclusion ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val actions = Modifier.focusProperties { canFocus = keyboard.current == index }
                    Row(
                        modifier = Modifier
                            .keyboardCollectionItem(keyboard, index)
                            .animateItem()
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {}
                            .indication(interactionSource, ripple())
                            .focusable(interactionSource = interactionSource)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayValue(exclusion),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = labelFor(exclusion.type),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val exclusionLabel = displayValue(exclusion)
                        Switch(
                            checked = exclusion.enabled,
                            onCheckedChange = { viewModel.setEnabled(exclusion.id, it) },
                            modifier = actions.semantics { contentDescription = exclusionLabel }
                        )
                        IconButton(onClick = { exclusionToRemove = exclusion }, modifier = actions) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(Res.string.settings_remove)
                            )
                        }
                    }
                }
            }
            VerticalScrollbar(listState, PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()))
        }
    }

    if (showAddDialog) {
        AddExclusionDialog(
            onAdd = { type, value ->
                viewModel.add(type, value)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddExclusionDialog(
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
                        OutlinedTextField(
                            value = value,
                            onValueChange = { value = it },
                            label = { Text(hintFor(type)) },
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
                        onAdd(type, if (type == ExclusionType.HIDDEN) "." else value.trim())
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = type == ExclusionType.HIDDEN || value.isNotBlank()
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
private fun displayValue(exclusion: Exclusion): String = when (exclusion.type) {
    ExclusionType.HIDDEN -> stringResource(Res.string.exclusions_dot_names)
    else -> exclusion.value
}

@Composable
private fun labelFor(type: ExclusionType): String = when (type) {
    ExclusionType.FILE_PATH -> stringResource(Res.string.exclusions_type_file)
    ExclusionType.FOLDER_PATH -> stringResource(Res.string.exclusions_type_folder)
    ExclusionType.EXTENSION -> stringResource(Res.string.exclusions_type_extension)
    ExclusionType.MIME_TYPE -> stringResource(Res.string.exclusions_type_mime)
    ExclusionType.PATH_PATTERN -> stringResource(Res.string.exclusions_type_pattern)
    ExclusionType.MAX_SIZE -> stringResource(Res.string.exclusions_type_max_size)
    ExclusionType.HIDDEN -> stringResource(Res.string.exclusions_type_hidden)
}

@Composable
private fun hintFor(type: ExclusionType): String = when (type) {
    ExclusionType.FILE_PATH -> "/storage/emulated/0/…/file.jpg"
    ExclusionType.FOLDER_PATH -> "/storage/emulated/0/WhatsApp"
    ExclusionType.EXTENSION -> "tmp"
    ExclusionType.MIME_TYPE -> "video/"
    ExclusionType.PATH_PATTERN -> "**/Screenshots/**"
    ExclusionType.MAX_SIZE -> stringResource(Res.string.exclusions_size_in_bytes)
    ExclusionType.HIDDEN -> ""
}
