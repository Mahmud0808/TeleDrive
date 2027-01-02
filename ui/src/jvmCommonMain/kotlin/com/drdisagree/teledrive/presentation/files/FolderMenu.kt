package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.presentation.downloads.DownloadPrompt
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_queued_for_download
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FolderMenu(
    private val scope: CoroutineScope,
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val makeAvailableOffline: MakeAvailableOfflineUseCase,
    private val downloadPrompt: DownloadPrompt,
    private val notify: (UiText) -> Unit
) {

    private val _folder = MutableStateFlow<DriveFolder?>(null)
    val folder: StateFlow<DriveFolder?> = _folder.asStateFlow()

    fun open(folderId: String) {
        scope.launch { _folder.value = load(folderId) }
    }

    suspend fun load(folderId: String): DriveFolder? =
        fileRepository.getFolder(folderId)?.copy(sizeBytes = fileRepository.folderSize(folderId))

    fun dismiss() {
        _folder.value = null
    }

    fun download(folderId: String) {
        scope.launch {
            downloadPrompt.request(fileRepository.fileIdsInTree(folderId)) { results ->
                results.forEach { it.failureText()?.let(notify) }
                if (results.isNotEmpty()) notifyQueued(results.size)
            }
        }
    }

    fun setAvailableOffline(folderId: String, available: Boolean) {
        scope.launch {
            val queued = makeAvailableOffline(emptyList(), listOf(folderId), available)
            if (queued > 0) notifyQueued(queued)
        }
    }

    fun change(action: suspend FileRepository.() -> Unit) {
        scope.launch { fileRepository.action() }
    }

    fun rename(folderId: String, name: String) {
        scope.launch { fileRepository.renameFolder(folderId, name).failureText()?.let(notify) }
    }

    fun move(folderId: String, targetFolderId: String?) {
        scope.launch { fileRepository.moveFolder(folderId, targetFolderId).failureText()?.let(notify) }
    }

    fun trash(folderId: String) {
        scope.launch {
            withContext(NonCancellable) { trashRepository.moveFolderToTrash(folderId) }.failureText()?.let(notify)
        }
    }

    private fun notifyQueued(count: Int) = notify(UiText.Resource(Res.string.files_queued_for_download, count))
}

private fun AppResult<*>.failureText(): UiText? = (this as? AppResult.Failure)?.error?.toUiText()
