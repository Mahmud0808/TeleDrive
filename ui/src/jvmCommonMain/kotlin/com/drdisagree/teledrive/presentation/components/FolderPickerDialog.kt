package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_create
import com.drdisagree.teledrive.resources.common_drive_root
import com.drdisagree.teledrive.resources.common_folder_name
import com.drdisagree.teledrive.resources.common_no_subfolders
import com.drdisagree.teledrive.resources.common_one_level
import com.drdisagree.teledrive.resources.files_new_folder
import com.drdisagree.teledrive.resources.files_search
import org.jetbrains.compose.resources.stringResource

/** Navigating into a folder does not select it; confirming targets the folder being shown. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FolderPickerDialog(
    title: String,
    confirmLabel: String,
    childrenOf: (String?) -> List<DriveFolder>,
    nameOf: (String) -> String,
    parentOf: (String) -> String?,
    excludedFolderIds: Set<String> = emptySet(),
    onCreateFolder: ((parentId: String?, name: String) -> Unit)? = null,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit,
    searchQuery: String = "",
    searching: Boolean = false,
    onSearchQueryChange: ((String) -> Unit)? = null,
    onSearchingChange: ((Boolean) -> Unit)? = null,
    searchResults: List<FolderSearchHit> = emptyList(),
    searchLoading: Boolean = false,
    onSelectSearchHit: ((FolderSearchHit) -> Unit)? = null
) {
    var currentId by remember { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf(false) }
    val children = childrenOf(currentId).filterNot { it.id in excludedFolderIds }
    val closeSearch: () -> Unit = { onSearchingChange?.invoke(false) }
    val canSearch = onSearchingChange != null && onSearchQueryChange != null

    GlassAlertDialog(
        onDismissRequest = { if (searching) closeSearch() else onDismiss() },
        modifier = Modifier.backspaceUp(
            if (searching) null else currentId?.let { id -> { currentId = parentOf(id) } }
        ),
        title = {
            FolderPickerTitle(
                title = title,
                searching = searching,
                canGoUp = currentId != null,
                onBack = {
                    if (searching) closeSearch() else currentId = parentOf(currentId!!)
                },
                onStartSearch = if (canSearch) {
                    { onSearchingChange(true) }
                } else {
                    null
                },
                onCreate = onCreateFolder?.let { { naming = true } }
            )
        },
        text = {
            FocusRingHost {
                Column(modifier = Modifier.imePadding()) {
                    if (searching && onSearchQueryChange != null) {
                        FolderPickerSearchContent(
                            query = searchQuery,
                            results = searchResults,
                            loading = searchLoading,
                            onQueryChange = onSearchQueryChange,
                            onSelectHit = { hit ->
                                onSelectSearchHit?.invoke(hit)
                                currentId = hit.folder.id
                            },
                            onClose = closeSearch
                        )
                    } else {
                        Row(
                            modifier = Modifier.padding(bottom = 8.dp),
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
                                text = currentId?.let(nameOf) ?: stringResource(Res.string.common_drive_root),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (children.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.common_no_subfolders),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val listState = remember(currentId) { LazyListState() }
                            val keyboard = rememberKeyboardCollection(listState)

                            Box(modifier = Modifier.weight(1f, fill = false)) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .heightIn(max = 280.dp)
                                        .keyboardCollection(keyboard, children.size)
                                ) {
                                    itemsIndexed(children, key = { _, it -> it.id }) { index, folder ->
                                        Row(
                                            modifier = Modifier
                                                .keyboardCollectionItem(keyboard, index)
                                                .fillMaxWidth()
                                                .clickable(role = Role.Button) { currentId = folder.id }
                                                .padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FolderGlyph(icon = folder.icon)
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                VerticalScrollbar(listState)
                            }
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

    CreateFolderDialog(
        visible = naming,
        searching = searching,
        currentId = currentId,
        onCreateFolder = onCreateFolder,
        onDismiss = { naming = false }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CreateFolderDialog(
    visible: Boolean,
    searching: Boolean,
    currentId: String?,
    onCreateFolder: ((parentId: String?, name: String) -> Unit)?,
    onDismiss: () -> Unit
) {
    if (!visible || searching || onCreateFolder == null) return

    var name by remember { mutableStateOf("") }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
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
                        onDismiss()
                    },
                    enabled = name.isNotBlank(),
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.common_create)) }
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
private fun FolderPickerTitle(
    title: String,
    searching: Boolean,
    canGoUp: Boolean,
    onBack: () -> Unit,
    onStartSearch: (() -> Unit)?,
    onCreate: (() -> Unit)?
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (searching || canGoUp) {
            val backLabel = stringResource(
                if (searching) Res.string.common_back else Res.string.common_one_level
            )

            IconTooltip(label = backLabel) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backLabel
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
        }

        Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (onStartSearch != null && !searching) {
            IconTooltip(label = stringResource(Res.string.files_search)) {
                IconButton(onClick = onStartSearch) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = stringResource(Res.string.files_search)
                    )
                }
            }
        }

        if (onCreate != null) {
            IconTooltip(label = stringResource(Res.string.files_new_folder)) {
                IconButton(onClick = onCreate, enabled = !searching) {
                    Icon(
                        Icons.Filled.CreateNewFolder,
                        contentDescription = stringResource(Res.string.files_new_folder)
                    )
                }
            }
        }
    }
}
