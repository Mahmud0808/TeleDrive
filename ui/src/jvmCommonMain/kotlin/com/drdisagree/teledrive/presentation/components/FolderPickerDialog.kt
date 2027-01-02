package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_nothing_matches_search
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_create
import com.drdisagree.teledrive.resources.common_drive_root
import com.drdisagree.teledrive.resources.common_folder_name
import com.drdisagree.teledrive.resources.common_no_subfolders
import com.drdisagree.teledrive.resources.common_one_level
import com.drdisagree.teledrive.resources.files_new_folder
import com.drdisagree.teledrive.resources.files_search
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Navigating into a folder does not select it; confirming targets the folder being shown. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FolderPickerDialog(
    title: String,
    confirmLabel: String,
    childrenOf: (String?) -> List<DriveFolder>?,
    nameOf: (String) -> String,
    parentOf: (String) -> String?,
    excludedFolderIds: Set<String> = emptySet(),
    searchFolders: suspend (String) -> List<FolderMatch>,
    onCreateFolder: ((parentId: String?, name: String) -> Unit)? = null,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var currentId by remember { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    var matches by remember { mutableStateOf<List<FolderMatch>?>(null) }
    val searching = query.isNotBlank()
    val children = childrenOf(currentId)?.filterNot { it.id in excludedFolderIds }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            matches = null
        } else {
            delay(SEARCH_DELAY_MS.milliseconds)
            matches = searchFolders(query.trim())
        }
    }

    val closeSearch = {
        searchOpen = false
        typing = false
        query = ""
    }

    val open: (String) -> Unit = { id ->
        currentId = id
        closeSearch()
    }

    GlassAlertDialog(
        onDismissRequest = if (searchOpen) closeSearch else onDismiss,
        modifier = Modifier
            .heightIn(max = pickerDialogMaxHeight())
            .backspaceUp(currentId?.takeUnless { typing }?.let { id -> { currentId = parentOf(id) } }),
        title = {
            PickerTitle(
                title = title,
                onUp = currentId?.takeUnless { searching }?.let { id -> { currentId = parentOf(id) } },
                onSearch = { searchOpen = true }.takeUnless { searchOpen },
                onNewFolder = { naming = true }.takeUnless { onCreateFolder == null || searching }
            )
        },
        text = {
            FocusRingHost {
                Column {
                    if (searchOpen) {
                        FolderSearchField(
                            query = query,
                            onQueryChange = { query = it },
                            onFocusChange = { typing = it },
                            onClose = closeSearch
                        )
                    }

                    if (!searching) {
                        CurrentFolderRow(
                            currentId?.let(nameOf) ?: stringResource(Res.string.common_drive_root)
                        )
                    }

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = searchOpen)
                            .heightIn(min = MIN_PICKER_LIST_HEIGHT)
                    ) {
                        if (searching) {
                            FolderMatches(matches, open)
                        } else {
                            FolderLevel(currentId, children, open)
                        }
                    }
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = { onConfirm(currentId) },
                    enabled = !searching,
                    shapes = ButtonDefaults.shapes()
                ) { Text(confirmLabel) }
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

    if (naming && onCreateFolder != null) {
        var name by remember { mutableStateOf("") }

        GlassAlertDialog(
            onDismissRequest = { naming = false },
            title = { Text(stringResource(Res.string.files_new_folder)) },
            text = {
                FocusRingHost {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(Res.string.common_folder_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().dpadExit()
                    )
                }
            },
            confirmButton = {
                FocusRingHost {
                    Button(
                        onClick = {
                            onCreateFolder(currentId, name.trim())
                            naming = false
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
private fun PickerTitle(
    title: String,
    onUp: (() -> Unit)?,
    onSearch: (() -> Unit)?,
    onNewFolder: (() -> Unit)?
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        onUp?.let {
            TitleAction(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.common_one_level), it)
            Spacer(Modifier.width(4.dp))
        }

        Text(title, modifier = Modifier.weight(1f))

        onSearch?.let {
            TitleAction(Icons.Filled.Search, stringResource(Res.string.files_search), it)
        }

        onNewFolder?.let {
            TitleAction(Icons.Filled.CreateNewFolder, stringResource(Res.string.files_new_folder), it)
        }
    }
}

@Composable
private fun TitleAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconTooltip(label = label) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = label)
        }
    }
}

@Composable
private fun CurrentFolderRow(name: String) {
    Row(
        modifier = Modifier.padding(start = PICKER_ROW_INSET, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Home,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FolderLevel(
    folderId: String?,
    children: List<DriveFolder>?,
    onOpen: (String) -> Unit
) {
    var previous by remember { mutableStateOf(emptyList<DriveFolder>()) }

    SideEffect {
        if (children != null) previous = children
    }

    if (children != null && children.isEmpty()) {
        PickerMessage(stringResource(Res.string.common_no_subfolders))
        return
    }

    val listState = remember(folderId) { LazyListState() }

    FolderPickerList(children ?: previous, listState, onOpen)
}

@Composable
private fun FolderMatches(matches: List<FolderMatch>?, onOpen: (String) -> Unit) {
    if (matches == null) return

    if (matches.isEmpty()) {
        PickerMessage(stringResource(Res.string.app_nothing_matches_search))
        return
    }

    val root = stringResource(Res.string.common_drive_root)
    val focusManager = LocalFocusManager.current

    FolderPickerList(
        folders = matches.map { it.folder },
        listState = remember(matches) { LazyListState() },
        onOpen = { id ->
            focusManager.clearFocus()
            onOpen(id)
        },
        locationOf = { index -> matches[index].location.ifEmpty { root } }
    )
}

@Composable
private fun PickerMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = PICKER_ROW_INSET)
    )
}

private const val SEARCH_DELAY_MS = 200L
