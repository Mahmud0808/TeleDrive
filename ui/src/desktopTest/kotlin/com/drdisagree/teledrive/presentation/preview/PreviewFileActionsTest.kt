package com.drdisagree.teledrive.presentation.preview

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_content_description_available_offline
import com.drdisagree.teledrive.resources.files_copied_all
import com.drdisagree.teledrive.resources.message_download_queued
import com.drdisagree.teledrive.resources.message_moved_count
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewFileActionsTest {

    private val moved = mutableListOf<Pair<List<String>, String?>>()
    private val copied = mutableListOf<Pair<List<String>, String?>>()
    private val offline = mutableListOf<Pair<List<String>, Boolean>>()
    private val downloads = mutableListOf<String>()

    private var failure: AppError? = null

    private val files = object : FileRepository by unused() {
        override suspend fun moveFiles(ids: List<String>, targetFolderId: String?): AppResult<Unit> {
            moved += ids to targetFolderId

            return failure?.let { AppResult.Failure(it) } ?: AppResult.Success(Unit)
        }

        override suspend fun copyFiles(ids: List<String>, targetFolderId: String?): AppResult<Int> {
            copied += ids to targetFolderId

            return failure?.let { AppResult.Failure(it) } ?: AppResult.Success(ids.size)
        }

        override suspend fun createFolder(parentId: String?, name: String): AppResult<DriveFolder> =
            AppResult.Failure(AppError.FolderNameTaken)

        override suspend fun setFilesAvailableOffline(ids: List<String>, available: Boolean) {
            offline += ids to available
        }

        override suspend fun filesByIds(ids: List<String>) = ids.map(::file)
    }

    private val transfers = object : TransferRepository by unused() {
        override suspend fun enqueueDownload(fileId: String, priority: Int): AppResult<String> {
            downloads += fileId

            return AppResult.Success(fileId)
        }
    }

    private val actions = PreviewFileActions(files, MakeAvailableOfflineUseCase(files, transfers))

    @Test
    fun `move and copy act on the open file only`() = runBlocking {
        val moveMessage = actions.move(REMOTE, "folder") as UiText.PluralResource
        val copyMessage = actions.copy(REMOTE, null) as UiText.PluralResource

        assertEquals(Res.plurals.message_moved_count, moveMessage.resource)
        assertEquals(Res.plurals.files_copied_all, copyMessage.resource)
        assertEquals(listOf(listOf(REMOTE) to "folder"), moved)
        assertEquals(listOf(listOf(REMOTE) to null), copied)
    }

    @Test
    fun `a failed move or copy shows the reason`() = runBlocking {
        failure = AppError.NotFound

        assertEquals(textOf(AppError.NotFound.toUiText()), textOf(actions.move(REMOTE, "gone")))
        assertEquals(textOf(AppError.NotFound.toUiText()), textOf(actions.copy(REMOTE, "gone")))
    }

    @Test
    fun `a cloud file made available offline is downloaded`() = runBlocking {
        val message = actions.setAvailableOffline(REMOTE, available = true)

        assertEquals(Res.string.message_download_queued, textOf(message))
        assertEquals(listOf(REMOTE), downloads)
    }

    @Test
    fun `a file already on the device is not downloaded again`() = runBlocking {
        val message = actions.setAvailableOffline(LOCAL, available = true)

        assertEquals(Res.string.common_content_description_available_offline, textOf(message))
        assertTrue(downloads.isEmpty())
    }

    @Test
    fun `removing from offline only clears the mark`() = runBlocking {
        assertNull(actions.setAvailableOffline(REMOTE, available = false))
        assertEquals(listOf(listOf(REMOTE) to false), offline)
        assertTrue(downloads.isEmpty())
    }

    @Test
    fun `a taken folder name is reported`() = runBlocking {
        val message = actions.createFolder(null, "Trips")

        assertEquals(textOf(AppError.FolderNameTaken.toUiText()), textOf(message))
    }

    private fun textOf(message: UiText?) = (message as UiText.Resource).resource

    private fun file(id: String) = DriveFile(
        id = id,
        folderId = null,
        name = "$id.jpg",
        sizeBytes = 1,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = if (id == LOCAL) "/storage/$id.jpg" else null,
        contentHash = null,
        chatId = 1,
        messageId = 1,
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.NONE,
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        isEncrypted = false,
        width = null,
        height = null,
        durationMs = null,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )

    private companion object {
        const val REMOTE = "remote"
        const val LOCAL = "local"
    }
}
