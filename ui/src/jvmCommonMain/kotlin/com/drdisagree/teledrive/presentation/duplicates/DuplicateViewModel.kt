package com.drdisagree.teledrive.presentation.duplicates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DuplicateGroup
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.IgnoreRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.presentation.common.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DuplicatesUiState(
    val groups: List<DuplicateGroup> = emptyList(),
    val selection: Set<String> = emptySet(),
    val loading: Boolean = true,
    val working: Boolean = false
) {
    val selectionMode: Boolean get() = selection.isNotEmpty()
    val selectionCount: Int get() = selection.size

    /** Copies "Clean all" would move to Trash: every file except each group's keeper. */
    val extraCopies: Int get() = groups.filter { it.isContentMatch }.sumOf { it.count - 1 }
    val reclaimableBytes: Long get() = groups.filter { it.isContentMatch }.sumOf { it.wastedBytes }
}

/** A snackbar line, with the ids an Undo would bring back. */
data class DuplicateMessage(val text: String, val undoIds: List<String> = emptyList())

/**
 * The copy "Clean all" keeps: one that is both uploaded and on this device first, then any
 * uploaded one, then any local one, and among equals the oldest.
 */
fun DuplicateGroup.suggestedKeeper(): DriveFile = files.sortedWith(
    compareByDescending<DriveFile> { it.hasRemoteCopy && it.hasLocalCopy }
        .thenByDescending { it.hasRemoteCopy }
        .thenByDescending { it.hasLocalCopy }
        .thenBy { it.addedAt }
        .thenBy { it.id }
).first()

@OptIn(ExperimentalCoroutinesApi::class)
class DuplicateViewModel(
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val ignoreRepository: IgnoreRepository
) : ViewModel() {

    private val selection = MutableStateFlow<Set<String>>(emptySet())
    private val refresh = MutableStateFlow(0)
    private val working = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<DuplicateMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<DuplicateMessage> = _messages.asSharedFlow()

    val uiState: StateFlow<DuplicatesUiState> = refresh
        .flatMapLatest { generation ->
            flow {
                // Only the first load shows the spinner; refreshes after a cleanup keep the old
                // list on screen until the new one is ready, so rows animate out instead of
                // the whole screen flashing.
                if (generation == 0) emit(DuplicatesUiState(loading = true))
                emit(
                    DuplicatesUiState(
                        groups = runCatching { fileRepository.duplicateGroups() }.getOrDefault(
                            emptyList()
                        ),
                        loading = false
                    )
                )
            }
        }
        .combine(selection) { state, selected ->
            state.copy(selection = selected)
        }
        .combine(working) { state, busy -> state.copy(working = busy) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DuplicatesUiState())

    fun toggleSelection(fileId: String) {
        selection.update { if (fileId in it) it - fileId else it + fileId }
    }

    fun selectAll() {
        selection.update { current ->
            if (uiState.value.groups.all { group -> group.files.all { it.id in current } }) {
                emptySet()
            } else {
                uiState.value.groups.flatMap { group -> group.files }.map { it.id }.toSet()
            }
        }
    }

    /** Selects every copy except the suggested keeper of each group. */
    fun selectExtraCopies() {
        selection.update {
            uiState.value.groups.filter { it.isContentMatch }.flatMap { group ->
                val keep = group.suggestedKeeper().id
                group.files.filter { it.id != keep }.map { it.id }
            }.toSet()
        }
    }

    fun clearSelection() {
        selection.update { emptySet() }
    }

    fun trashSelected() {
        val ids = selection.value
        clearSelection()
        removeCopies(ids)
    }

    /** Deletes one copy. */
    fun trashOne(fileId: String) = removeCopies(setOf(fileId))

    /** Keeps [keepId] and moves every other copy in its group to Trash. */
    fun keepOnly(groupKey: String, keepId: String) {
        val group = uiState.value.groups.firstOrNull { it.key == groupKey } ?: return
        removeCopies(group.files.filter { it.id != keepId }.map { it.id }.toSet())
    }

    /** One tap cleanup: keeps the suggested copy of every group and removes the rest. */
    fun cleanAll() {
        val ids = uiState.value.groups.filter { it.isContentMatch }.flatMap { group ->
            val keep = group.suggestedKeeper().id
            group.files.filter { it.id != keep }.map { it.id }
        }.toSet()
        clearSelection()
        removeCopies(ids)
    }

    /**
     * Marks every removed copy's exact path as ignored first, then moves the copies to Trash.
     * Without the ignore entry the next backup scan would find the file still on disk and
     * either restore it from Trash or upload it again. Paths still used by a remaining copy
     * are never ignored, so the kept file keeps backing up.
     */
    private fun removeCopies(ids: Set<String>) {
        if (ids.isEmpty()) return
        val groups = uiState.value.groups
        viewModelScope.launch {
            working.value = true
            val affected = groups.filter { group -> group.files.any { it.id in ids } }
            val removing = affected.flatMap { it.files }.filter { it.id in ids }.distinctBy { it.id }
            val keptPaths = affected.flatMap { it.files }
                .filter { it.id !in ids }
                .mapNotNull { it.localPath }
                .toSet()
            val removedIds = removing.map { it.id }
            val freed = removing.sumOf { it.sizeBytes }
            withContext(NonCancellable) {
                removing.forEach { file ->
                    val path = file.localPath ?: return@forEach
                    if (path !in keptPaths) {
                        runCatching { ignoreRepository.addPathOnly(path, file.name, file.contentHash) }
                    }
                }
                if (removedIds.isNotEmpty()) trashRepository.moveFilesToTrash(removedIds)
            }
            working.value = false
            refresh.update { it + 1 }
            if (removedIds.isNotEmpty()) {
                _messages.tryEmit(
                    DuplicateMessage(
                        text = "${removedIds.size} moved to Trash · " +
                                "${Formatters.bytes(freed)} moved · check Trash to restore",
                        undoIds = removedIds
                    )
                )
            }
        }
    }

    /** Brings the copies back from Trash and lets them back up again. */
    fun undo(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            withContext(NonCancellable) {
                val files = runCatching { fileRepository.getFiles(ids) }.getOrDefault(emptyList())
                trashRepository.restoreFiles(ids)
                files.forEach { file ->
                    file.localPath?.let { runCatching { ignoreRepository.removePathOnly(it) } }
                }
            }
            refresh.update { it + 1 }
        }
    }
}
