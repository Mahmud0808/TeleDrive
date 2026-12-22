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

    @Test
    fun `search inside a folder covers its subfolders only`() = runBlocking {
        folders.upsert(FolderEntity("x", TEST_CHAT, null, "X", createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("y", TEST_CHAT, "x", "Y", createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("z", TEST_CHAT, null, "Z", createdAt = 1, modifiedAt = 1))
        files.upsert(file("top", "x"))
        files.upsert(file("deep", "y"))
        files.upsert(file("other", "z"))

        val spec = FileQuerySpec(chatId = TEST_CHAT, underFolderId = "x", nameQuery = ".txt")
        assertEquals(listOf("deep", "top"), files.idList(FileQueryBuilder.buildIds(spec)))

        val matches = folders.observeMatchingWithCountsScoped("%", TEST_CHAT, false, false, 10, underId = "x").first()
        assertEquals(listOf("y"), matches.map { it.folder.id })
    }

    @Test
    fun `storage counts only uploaded files outside hidden and archived folders`() = runBlocking {
        folders.upsert(FolderEntity("h", TEST_CHAT, null, "H", isHidden = true, createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("hc", TEST_CHAT, "h", "HC", createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("a", TEST_CHAT, null, "A", isArchived = true, createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("v", TEST_CHAT, null, "V", createdAt = 1, modifiedAt = 1))
        files.upsert(file("hidden", "hc"))
        files.upsert(file("archived", "a"))
        files.upsert(file("visible", "v"))
        files.upsert(file("queued", "v").copy(messageId = null))

        val usage = files.observeUsageByCategory(TEST_CHAT).first()
        assertEquals(1, usage.sumOf { it.fileCount })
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
        messageId = 1,
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.NONE,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )
}
