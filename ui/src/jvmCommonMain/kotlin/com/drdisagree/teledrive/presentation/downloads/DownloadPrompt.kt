package com.drdisagree.teledrive.presentation.downloads

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch

/** Queues downloads, asking first when some of the files are already on this device. */
class DownloadPrompt(
    private val scope: CoroutineScope,
    private val fileRepository: FileRepository,
    private val transferRepository: TransferRepository
) {

    private val _conflict = MutableStateFlow<DownloadConflict?>(null)
    val conflict: StateFlow<DownloadConflict?> = _conflict.asStateFlow()

    suspend fun request(ids: List<String>, onQueued: (List<AppResult<String>>) -> Unit = {}) {
        fileRepository.reconcileLocalCopies(ids)
        val existing = fileRepository.filesByIds(ids).filter { it.hasRemoteCopy && it.hasLocalCopy }

        if (existing.isEmpty()) {
            onQueued(ids.map { transferRepository.enqueueDownload(it) })
        } else {
            _conflict.value = DownloadConflict(existing.map { it.name }, ids, onQueued)
        }
    }

    fun replace() = resolve { transferRepository.enqueueReplacement(it) }

    fun keepBoth() = resolve { transferRepository.enqueueDownload(it) }

    fun cancel() {
        _conflict.value = null
    }

    private fun resolve(enqueue: suspend (String) -> AppResult<String>) {
        val conflict = _conflict.getAndUpdate { null } ?: return
        scope.launch { conflict.onQueued(conflict.ids.map { enqueue(it) }) }
    }
}
