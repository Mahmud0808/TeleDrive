package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_no_results
import com.drdisagree.teledrive.resources.app_nothing_matches_search
import com.drdisagree.teledrive.resources.common_clear
import com.drdisagree.teledrive.resources.common_drive_root
import com.drdisagree.teledrive.resources.files_search
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ColumnScope.FolderPickerSearchContent(
    query: String,
    results: List<FolderSearchHit>,
    loading: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectHit: (FolderSearchHit) -> Unit,
    onClose: () -> Unit
) {
    val listState = rememberLazyListState()
    val keyboard = rememberKeyboardCollection(listState)
    val focusRing = LocalFocusRing.current
    val trimmed = query.trim()

    LaunchedEffect(trimmed) { listState.scrollToItem(0) }

    FolderPickerSearchField(
        query = query,
        onQueryChange = onQueryChange,
        onMoveDown = {
            focusRing && results.isNotEmpty() && runCatching {
                keyboard.requester(keyboard.current).requestFocus()
            }.isSuccess
        },
        onClose = onClose
    )

    when {
        loading -> LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = SEARCH_PROGRESS_BOTTOM_PADDING)
        )

        trimmed.isNotEmpty() && results.isEmpty() -> FolderPickerSearchEmpty()

        results.isNotEmpty() -> FolderPickerSearchResults(
            results = results,
            listState = listState,
            keyboard = keyboard,
            onSelectHit = onSelectHit,
            onClose = onClose,
            modifier = Modifier
                .weight(1f, fill = false)
                .heightIn(max = SEARCH_LIST_MAX_HEIGHT)
        )
    }
}

@Composable
private fun FolderPickerSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onMoveDown: () -> Boolean,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputModeManager = LocalInputModeManager.current

    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(Res.string.files_search)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconTooltip(label = stringResource(Res.string.common_clear)) {
                    IconButton(
                        onClick = {
                            onQueryChange("")
                            focusRequester.requestFocus()
                        }
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(Res.string.common_clear)
                        )
                    }
                }
            }
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = SEARCH_FIELD_BOTTOM_PADDING)
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { event ->
                handleSearchFieldKey(event, inputModeManager, onMoveDown, onClose)
            }
            .dpadExit()
    )
}

private fun handleSearchFieldKey(
    event: KeyEvent,
    inputModeManager: InputModeManager,
    onMoveDown: () -> Boolean,
    onClose: () -> Unit
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false

    return when (event.key) {
        Key.Escape -> {
            onClose()
            true
        }

        Key.DirectionDown -> {
            inputModeManager.requestInputMode(InputMode.Keyboard)
            onMoveDown()
        }

        else -> false
    }
}

@Composable
private fun FolderPickerSearchResults(
    results: List<FolderSearchHit>,
    listState: LazyListState,
    keyboard: KeyboardCollectionState,
    onSelectHit: (FolderSearchHit) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val driveRootLabel = stringResource(Res.string.common_drive_root)
    val shortcuts = remember(onClose) { CollectionShortcuts(onBack = onClose) }

    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.keyboardCollection(keyboard, results.size, shortcuts)
        ) {
            itemsIndexed(results, key = { _, hit -> hit.folder.id }) { index, hit ->
                FolderSearchHitRow(
                    hit = hit,
                    driveRootLabel = driveRootLabel,
                    onClick = { onSelectHit(hit) },
                    modifier = Modifier.keyboardCollectionItem(keyboard, index)
                )
            }
        }

        VerticalScrollbar(listState)
    }
}

@Composable
private fun FolderSearchHitRow(
    hit: FolderSearchHit,
    driveRootLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = SEARCH_HIT_VERTICAL_PADDING),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FolderGlyph(icon = hit.folder.icon)
        Spacer(Modifier.width(SEARCH_HIT_ICON_SPACING))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = hit.folder.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = hit.parentPath.ifEmpty { driveRootLabel },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.StartEllipsis
            )
        }
    }
}

@Composable
private fun FolderPickerSearchEmpty() {
    Column(modifier = Modifier.padding(vertical = SEARCH_EMPTY_VERTICAL_PADDING)) {
        Text(
            text = stringResource(Res.string.app_no_results),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(Res.string.app_nothing_matches_search),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val SEARCH_LIST_MAX_HEIGHT = 280.dp
private val SEARCH_FIELD_BOTTOM_PADDING = 8.dp
private val SEARCH_PROGRESS_BOTTOM_PADDING = 4.dp
private val SEARCH_HIT_VERTICAL_PADDING = 10.dp
private val SEARCH_HIT_ICON_SPACING = 12.dp
private val SEARCH_EMPTY_VERTICAL_PADDING = 16.dp
