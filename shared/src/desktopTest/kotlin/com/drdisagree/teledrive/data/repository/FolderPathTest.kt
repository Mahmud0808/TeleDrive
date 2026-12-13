package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.FileQueryBuilder
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPathTest {

    private val harness = SyncHarness()
    private val folders = harness.database.folderDao()
    private val files = harness.database.fileDao()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `a folder inside a hidden folder lists its files`() = runBlocking {
        folders.upsert(FolderEntity("x", TEST_CHAT, null, "X", isHidden = true, createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("y", TEST_CHAT, "x", "Y", createdAt = 1, modifiedAt = 1))
        files.upsert(file("inside", "y"))
        val path = folders.observePath("y").first()
        assertEquals(listOf("x", "y"), path.map { it.id })
        val spec = FileQuerySpec(
            chatId = TEST_CHAT,
            folderId = "y",
            filterByFolder = true,
            showHidden = path.any { it.isHidden },
            showArchived = path.any { it.isArchived }
        )
        assertEquals(listOf("inside"), files.idList(FileQueryBuilder.buildIds(spec)))
    }

    @Test
    fun `equal sizes fall back to name order`() = runBlocking {
        folders.upsert(FolderEntity("y", TEST_CHAT, null, "Y", createdAt = 1, modifiedAt = 1))
        listOf("b10", "b2", "a").forEach { files.upsert(file(it, "y")) }
        val spec = FileQuerySpec(
            chatId = TEST_CHAT,
            folderId = "y",
            filterByFolder = true,
            sortField = FileSortField.SIZE,
            sortDirection = SortDirection.DESCENDING
        )
        assertEquals(listOf("a", "b2", "b10"), files.idList(FileQueryBuilder.buildIds(spec)))
    }

    private fun file(id: String, folderId: String) = FileEntity(
        id = id,
        folderId = folderId,
        name = "$id.txt",
        sizeBytes = 1,
        mimeType = "text/plain",
        category = FileCategory.DOCUMENT,
        localPath = null,
        contentHash = null,
        chatId = TEST_CHAT,
        messageId = null,
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.NONE,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )
}
