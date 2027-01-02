package com.drdisagree.teledrive.presentation.files

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.presentation.components.FolderPickerDialog
import com.drdisagree.teledrive.presentation.components.FolderSearchHit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
internal fun FolderPickerHost(
    title: String,
    confirmLabel: String,
    loadChildren: suspend (String?) -> List<DriveFolder>,
    createFolder: suspend (String?, String) -> Boolean,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit,
    excludedFolderIds: Set<String> = emptySet()
) {
    val fileRepository = koinInject<FileRepository>()
    val folderSearch = remember(fileRepository) { FolderPickerSearch(fileRepository) }
    val childrenCache = remember { mutableStateMapOf<String, List<DriveFolder>>() }
    val namesCache = remember { mutableStateMapOf<String, String>() }
    val parentsCache = remember { mutableStateMapOf<String, String?>() }
    var requestedLevel by remember { mutableStateOf<String?>(ROOT_KEY) }
    var reloadToken by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val searchState = rememberFolderPickerSearchState(folderSearch, excludedFolderIds)

    LaunchedEffect(requestedLevel, reloadToken) {
        val level = requestedLevel ?: return@LaunchedEffect
        val parentId = level.takeIf { it != ROOT_KEY }
        val folders = loadChildren(parentId)

        childrenCache[level] = folders
        folders.forEach { folder ->
            namesCache[folder.id] = folder.name
            parentsCache[folder.id] = parentId
        }
    }

    FolderPickerDialog(
        title = title,
        confirmLabel = confirmLabel,
        childrenOf = { parentId ->
            val key = parentId ?: ROOT_KEY
            childrenCache[key] ?: run {
                requestedLevel = key
                emptyList()
            }
        },
        nameOf = { namesCache[it].orEmpty() },
        parentOf = { parentsCache[it] },
        excludedFolderIds = excludedFolderIds,
        onCreateFolder = { parentId, name ->
            scope.launch {
                if (createFolder(parentId, name)) {
                    childrenCache.remove(parentId ?: ROOT_KEY)
                    requestedLevel = parentId ?: ROOT_KEY
                    reloadToken++
                }
            }
        },
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        searchQuery = searchState.query,
        searching = searchState.searching,
        onSearchQueryChange = searchState::onQueryChange,
        onSearchingChange = searchState::onSearchingChange,
        searchResults = searchState.results,
        searchLoading = searchState.loading,
        onSelectSearchHit = { hit ->
            cachePath(hit, namesCache, parentsCache)
            searchState.clear()
        }
    )
}

@Composable
private fun rememberFolderPickerSearchState(
    folderSearch: FolderPickerSearch,
    excludedFolderIds: Set<String>
): FolderPickerSearchState {
    val state = remember(folderSearch) { FolderPickerSearchState() }
    val trimmed = state.trimmedQuery

    LaunchedEffect(state.searching, trimmed, excludedFolderIds) {
        if (!state.searching || trimmed.isEmpty()) {
            state.results = emptyList()
            state.loading = false
        } else {
            state.results = emptyList()
            state.loading = true
            delay(SEARCH_DEBOUNCE_MS)
            state.results = folderSearch.search(trimmed, excludedFolderIds)
            state.loading = false
        }
    }

    return state
}

internal fun cachePath(
    hit: FolderSearchHit,
    namesCache: MutableMap<String, String>,
    parentsCache: MutableMap<String, String?>
) {
    hit.path.forEachIndexed { index, node ->
        namesCache[node.id] = node.name
        parentsCache[node.id] = hit.path.getOrNull(index - 1)?.id
    }
}

private const val ROOT_KEY = "__root__"
private const val SEARCH_DEBOUNCE_MS = 250L
