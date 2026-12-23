package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.LogSink
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.data.local.entity.DriveFileStates
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveFileStatesTest {

    private val harness = SyncHarness()
    private val database = harness.database

    @After
    fun tearDown() {
        SafeLog.verbose = false
        SafeLog.sink = null
        harness.close()
    }

    @Test
    fun `an empty drive counts nothing`() = runBlocking {
        assertEquals(DriveFileStates(0, 0, 0, 0, 0, 0, 0, 0, 0, 0), states())
    }

    @Test
    fun `files are counted by what keeps them out of view`() = runBlocking {
        folder("hidden", isHidden = true)
        folder("inside", parentId = "hidden")
        folder("archived", isArchived = true)

        file("visible")
        file("queued", messageId = null, state = BackupState.QUEUED)
        file("trashed", trashedAt = 1)
        file("hidden-file", isHidden = true)
        file("in-hidden-folder", folderId = "inside")
        file("in-archived-folder", folderId = "archived")
        file("other-drive", chatId = OTHER_CHAT)
        file("no-drive", chatId = null)

        backup("visible")
        backup("gone")

        val expected = DriveFileStates(
            total = 6,
            visible = 2,
            trashed = 1,
            hidden = 2,
            archived = 1,
            uploaded = 5,
            queued = 1,
            elsewhere = 2,
            finishedBackups = 2,
            finishedWithoutFile = 1
        )
        assertEquals(expected, states())
    }

    @Test
    fun `a full sync logs counts without names or ids`() = runBlocking {
        val lines = mutableListOf<String>()
        SafeLog.verbose = true
        SafeLog.sink = LogSink { _, _, message, _ -> lines += message }

        harness.telegram.documents = listOf(
            document(1, harness.caption(manifest("secret-id", "secret-name.jpg", folderPath = "secret-folder")))
        )

        harness.newSync().fullResync()

        val counts = lines.filter { it.startsWith("Channel: ") || it.startsWith("Drive files: ") }
        assertEquals(2, counts.size)
        assertTrue(counts.first().contains("1 distinct files"))
        assertTrue(counts.last().contains("visible=1"))
        assertFalse(counts.any { it.contains("secret") || it.contains(TEST_CHAT.toString()) })
    }

    private suspend fun states() = database.fileDao().driveFileStates(TEST_CHAT)

    private suspend fun folder(
        id: String,
        parentId: String? = null,
        isHidden: Boolean = false,
        isArchived: Boolean = false
    ) = database.folderDao().upsert(
        FolderEntity(
            id = id,
            chatId = TEST_CHAT,
            parentId = parentId,
            name = id,
            isHidden = isHidden,
            isArchived = isArchived,
            createdAt = 1,
            modifiedAt = 1
        )
    )

    private suspend fun file(
        id: String,
        chatId: Long? = TEST_CHAT,
        folderId: String? = null,
        messageId: Long? = 1,
        state: BackupState = BackupState.BACKED_UP,
        trashedAt: Long? = null,
        isHidden: Boolean = false
    ) = database.fileDao().upsert(
        FileEntity(
            id = id,
            folderId = folderId,
            name = "$id.jpg",
            sizeBytes = 1,
            mimeType = "image/jpeg",
            category = FileCategory.IMAGE,
            localPath = null,
            contentHash = null,
            chatId = chatId,
            messageId = messageId,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = state,
            isHidden = isHidden,
            trashedAt = trashedAt,
            createdAt = 1,
            modifiedAt = 1,
            addedAt = 1
        )
    )

    private suspend fun backup(fileId: String) = database.transferDao().upsert(
        TransferEntity(
            id = "transfer-$fileId",
            type = TransferType.BACKUP,
            fileId = fileId,
            displayName = fileId,
            localPath = null,
            chatId = TEST_CHAT,
            messageId = null,
            remoteFileId = null,
            sizeBytes = 1,
            state = TransferState.COMPLETED,
            createdAt = 1,
            updatedAt = 1
        )
    )

    private companion object {
        const val OTHER_CHAT = 88L
    }
}
