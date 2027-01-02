package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderSizesTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val repository = repository()

    @After
    fun tearDown() = harness.close()

    private suspend fun addFolder(id: String, parentId: String? = null, hidden: Boolean = false) =
        database.folderDao().upsert(
            FolderEntity(id, TEST_CHAT, parentId, id, createdAt = 1, modifiedAt = 1, isHidden = hidden)
        )

    private suspend fun addFile(id: String, folderId: String?, size: Long, trashedAt: Long? = null) =
        database.fileDao().upsert(
            FileEntity(
                id = id,
                folderId = folderId,
                name = id,
                sizeBytes = size,
                mimeType = "image/jpeg",
                category = FileCategory.IMAGE,
                localPath = null,
                contentHash = null,
                chatId = TEST_CHAT,
                messageId = null,
                remoteFileId = null,
                remoteUniqueId = id,
                backupState = BackupState.BACKED_UP,
                trashedAt = trashedAt,
                createdAt = 1,
                modifiedAt = 1,
                addedAt = 1
            )
        )

    private suspend fun topFolders(
        showHidden: Boolean = false,
        sortField: FileSortField = FileSortField.NAME
    ) = repository.observeFolders(
        parentId = null,
        showHidden = showHidden,
        showArchived = false,
        sortField = sortField,
        sortDirection = SortDirection.DESCENDING
    ).first()

    @Test
    fun `a folder counts the files in its subfolders`() = runBlocking {
        addFolder("top")
        addFolder("middle", parentId = "top")
        addFolder("deep", parentId = "middle")
        addFile("a", "top", SMALL)
        addFile("b", "middle", MEDIUM)
        addFile("c", "deep", LARGE)
        addFile("outside", null, LARGE)

        assertEquals(SMALL + MEDIUM + LARGE, topFolders().single().sizeBytes)
        assertEquals(MEDIUM + LARGE, repository.folderSize("middle"))
    }

    @Test
    fun `files in the trash are left out`() = runBlocking {
        addFolder("top")
        addFile("kept", "top", SMALL)
        addFile("trashed", "top", MEDIUM, trashedAt = 1)

        assertEquals(SMALL, topFolders().single().sizeBytes)
    }

    @Test
    fun `hidden subfolders count only when hidden items are shown`() = runBlocking {
        addFolder("top")
        addFolder("secret", parentId = "top", hidden = true)
        addFile("open", "top", SMALL)
        addFile("private", "secret", MEDIUM)

        assertEquals(SMALL, topFolders().single().sizeBytes)
        assertEquals(SMALL + MEDIUM, topFolders(showHidden = true).single().sizeBytes)
    }

    @Test
    fun `sorting by size uses the real size`() = runBlocking {
        addFolder("many small")
        addFolder("one big")
        addFile("a", "many small", SMALL)
        addFile("b", "many small", SMALL)
        addFile("c", "one big", LARGE)

        assertEquals(
            listOf("one big", "many small"),
            topFolders(sortField = FileSortField.SIZE).map { it.name }
        )
    }

    @Test
    fun `an empty folder has no size`() = runBlocking {
        addFolder("empty")

        assertEquals(0L, topFolders().single().sizeBytes)
    }

    private fun repository() = FileRepositoryImpl(
        fileDao = database.fileDao(),
        folderDao = database.folderDao(),
        publishScheduler = harness.scheduler,
        localCopyDeleter = unused(),
        telegramClient = harness.telegram,
        manifestCodec = harness.codec,
        folderPathResolver = harness.folderPaths,
        activeChannel = harness.activeChannel,
        noteStore = harness.noteStore,
        streamCrypto = StreamCrypto(),
        driveKeys = testDriveKeys(),
        settingsRepository = harness.settings,
        fileImporter = unused(),
        mediaMetadataExtractor = unused(),
        downloadWriter = unused(),
        transferRepository = unused()
    )

    private companion object {
        const val SMALL = 1L
        const val MEDIUM = 10L
        const val LARGE = 100L
    }
}
