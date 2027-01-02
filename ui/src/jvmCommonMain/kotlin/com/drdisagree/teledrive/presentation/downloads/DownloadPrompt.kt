package com.drdisagree.teledrive.presentation.downloads

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.files.FileConflictChoice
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
            _conflict.value = DownloadConflict(existing, ids, onQueued)
        }
    }

    fun replace() = resolveAll(FileConflictChoice.REPLACE)

    fun keepBoth() = resolveAll(FileConflictChoice.KEEP_BOTH)

    fun cancel() {
        _conflict.value = null
    }

    private fun resolveAll(choice: FileConflictChoice) {
        val size = _conflict.value?.existing?.size ?: return
        resolve(List(size) { choice })
    }

    fun resolve(choices: List<FileConflictChoice>) {
        val conflict = _conflict.getAndUpdate { null } ?: return
        val decided = conflict.existing.map { it.id }.zip(choices).toMap()

        scope.launch {
            val results = conflict.ids
                .filter { decided[it] != FileConflictChoice.SKIP }
                .map { id ->
                    if (decided[id] == FileConflictChoice.REPLACE) {
                        transferRepository.enqueueReplacement(id)
                    } else {
                        transferRepository.enqueueDownload(id)
                    }
                }

            if (results.isNotEmpty()) conflict.onQueued(results)
        }
    }
}
