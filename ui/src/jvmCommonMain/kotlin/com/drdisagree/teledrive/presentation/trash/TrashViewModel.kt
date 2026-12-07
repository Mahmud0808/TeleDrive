package com.drdisagree.teledrive.presentation.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drdisagree.teledrive.resources.trash_emptying
import com.drdisagree.teledrive.resources.trash_delete_partial
import com.drdisagree.teledrive.resources.trash_deleted_permanently
import com.drdisagree.teledrive.resources.trash_deleting_items
import com.drdisagree.teledrive.resources.trash_restored_partial
import com.drdisagree.teledrive.resources.trash_restored
import com.drdisagree.teledrive.resources.trash_restoring_items
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.message_trash_emptied
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.TrashItem
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.IgnoreRepository
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.toUiText
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TrashViewModel(
    private val trashRepository: TrashRepository,
    private val settingsRepository: SettingsRepository,
    private val fileRepository: FileRepository,
    private val ignoreRepository: IgnoreRepository
) : ViewModel() {

    private val selection = MutableStateFlow<Set<String>>(emptySet())
    private val working = MutableStateFlow<UiText?>(null)
    private val expanded = MutableStateFlow<Set<String>>(emptySet())
    private val cache = MutableStateFlow(TrashTreeCache())
    private var rangeBase: Set<String>? = null

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val trashTree = trashRepository.observeTrash().map { items ->
        val folderIds = items.filterIsInstance<TrashItem.Folder>().map { it.folder.id }
        items to trashRepository.trashedChildCounts(folderIds)
    }

    val uiState: StateFlow<TrashUiState> = combine(
        trashTree,
        combine(selection, working) { selected, busy -> selected to busy },
        settingsRepository.preferences,
        expanded,
        cache
    ) { tree, selectionAndWork, prefs, expandedIds, loaded ->
        val (selected, busy) = selectionAndWork
        val (items, rootCounts) = tree
        val childMap = loaded.children
        val childCounts = rootCounts + loaded.counts
        TrashUiState(
            items = items,
            rows = flatten(items, expandedIds, childMap, childCounts, depth = 0),
            selection = selected,
            working = busy,
            autoClearDays = prefs.trashAutoClearDays,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrashUiState())

    fun toggleExpanded(folderId: String) {
        val opening = folderId !in expanded.value
        if (opening) {
            expanded.update { it + folderId }
            if (folderId !in cache.value.children) {
                viewModelScope.launch {
                    val loaded = trashRepository.trashedChildren(folderId)
                    val nestedFolderIds = loaded
                        .filterIsInstance<TrashItem.Folder>()
                        .map { it.folder.id }
                    val nestedCounts = trashRepository.trashedChildCounts(nestedFolderIds)
                    cache.update { current ->
                        current.copy(
                            children = current.children + (folderId to loaded),
                            counts = current.counts + nestedCounts
                        )
                    }
                }
            }
        } else {
            val closing = descendantFolderIds(folderId) + folderId
            expanded.update { it - closing }
        }
    }

    private fun descendantFolderIds(folderId: String): Set<String> {
        val result = mutableSetOf<String>()
        var frontier = listOf(folderId)
        var guard = 0
        while (frontier.isNotEmpty() && guard++ < MAX_TREE_DEPTH) {
            frontier = frontier.flatMap { parent ->
                cache.value.children[parent]
                    .orEmpty()
                    .filterIsInstance<TrashItem.Folder>()
                    .map { it.folder.id }
            }
            result += frontier
        }
        return result
    }

    private fun flatten(
        items: List<TrashItem>,
        expandedIds: Set<String>,
        childMap: Map<String, List<TrashItem>>,
        childCounts: Map<String, Int>,
        depth: Int
    ): List<TrashRow> = items.flatMap { item ->
        val loaded = childMap[item.id]
        val hasChildren = when {
            loaded != null -> loaded.isNotEmpty()
            item is TrashItem.Folder -> (childCounts[item.id] ?: 0) > 0
            else -> false
        }
        val isOpen = hasChildren && item.id in expandedIds
        val row = TrashRow(
            item = item,
            depth = depth,
            expandable = hasChildren,
            expanded = isOpen
        )
        if (isOpen) {
            listOf(row) + flatten(
                loaded.orEmpty(),
                expandedIds,
                childMap,
                childCounts,
                depth + 1
            )
        } else {
            listOf(row)
        }
    }

    fun toggleSelection(id: String) = selection.update {
        if (id in it) it - id else it + id
    }

    fun clearSelection() = selection.update { emptySet() }

    fun selectAll() = selection.update {
        uiState.value.rows.filter { row -> row.selectable }.map { row -> row.item.id }.toSet()
    }

    fun startRangeSelection() {
        rangeBase = selection.value
    }

    fun extendRangeSelection(ids: List<String>) {
        val base = rangeBase ?: return
        selection.update { base + ids }
    }

    fun endRangeSelection() {
        rangeBase = null
    }

    fun restoreSelected() {
        val (fileIds, folderIds) = partitionSelection()
        val total = fileIds.size + folderIds.size
        clearSelection()
        viewModelScope.launch {
            working.value = UiText.PluralResource(Res.plurals.trash_restoring_items, total, total)
            var failed = 0
            withContext(NonCancellable) {
                // Copies removed by the duplicate cleanup were ignored by exact path; restoring
                // one means the user wants it back, so it backs up again.
                val restoredPaths = if (fileIds.isEmpty()) emptyList() else runCatching {
                    fileRepository.getFiles(fileIds).mapNotNull { it.localPath }
                }.getOrDefault(emptyList())
                if (fileIds.isNotEmpty() &&
                    trashRepository.restoreFiles(fileIds) is AppResult.Failure
                ) {
                    failed += fileIds.size
                } else {
                    restoredPaths.forEach { path ->
                        runCatching { ignoreRepository.removePathOnly(path) }
                    }
                }
                folderIds.forEach { folderId ->
                    if (trashRepository.restoreFolder(folderId) is AppResult.Failure) failed++
                }
            }
            working.value = null
            _messages.tryEmit(
                if (failed == 0) {
                    UiText.Resource(Res.string.trash_restored, total)
                } else {
                    UiText.Resource(Res.string.trash_restored_partial, total - failed, failed)
                }
            )
        }
    }

    fun deleteSelectedForever() {
        val (fileIds, folderIds) = partitionSelection()
        val total = fileIds.size + folderIds.size
        clearSelection()
        viewModelScope.launch {
            working.value = UiText.PluralResource(Res.plurals.trash_deleting_items, total, total)
            var failed = 0
            var lastError: UiText? = null
            withContext(NonCancellable) {
                if (fileIds.isNotEmpty()) {
                    val result = trashRepository.deleteFilesPermanently(fileIds)
                    if (result is AppResult.Failure) {
                        failed += fileIds.size
                        lastError = result.error.toUiText()
                    }
                }
                folderIds.forEach { folderId ->
                    val result = trashRepository.deleteFolderPermanently(folderId)
                    if (result is AppResult.Failure) {
                        failed++
                        lastError = result.error.toUiText()
                    }
                }
            }
            working.value = null
            _messages.tryEmit(
                when {
                    failed == 0 -> UiText.Resource(Res.string.trash_deleted_permanently, total)
                    else -> lastError
                        ?: UiText.Resource(Res.string.trash_delete_partial, failed, total)
                }
            )
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            working.value = UiText.Resource(Res.string.trash_emptying)
            val result = withContext(NonCancellable) { trashRepository.emptyTrash() }
            working.value = null
            when (result) {
                is AppResult.Success -> _messages.tryEmit(UiText.Resource(Res.string.message_trash_emptied))
                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private fun partitionSelection(): Pair<List<String>, List<String>> {
        val selected = selection.value
        val items = uiState.value.items
        val fileIds = items.filterIsInstance<TrashItem.File>()
            .map { it.file.id }
            .filter { it in selected }
        val folderIds = items.filterIsInstance<TrashItem.Folder>()
            .map { it.folder.id }
            .filter { it in selected }
        return fileIds to folderIds
    }

    private companion object {
        const val MAX_TREE_DEPTH = 64
    }
}
