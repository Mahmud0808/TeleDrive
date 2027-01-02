package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnhideTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val repository = repository()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `unhide restores a selection in place and keeps separately hidden children private`() =
        runBlocking {
            val folders = database.folderDao()
            folders.upsert(FolderEntity("parent", TEST_CHAT, null, "Parent", createdAt = 1, modifiedAt = 2))
            folders.upsert(FolderEntity("child", TEST_CHAT, "parent", "Child", createdAt = 1, modifiedAt = 2))

            val selection = listOf("first", "second")
            selection.forEachIndexed { index, id -> database.fileDao().upsert(row(id, index + 1L)) }
            val nested = row("nested", 3).copy(folderId = "child", isFavorite = true)
            database.fileDao().upsert(nested)
            database.fileDao().upsert(row("private", 4).copy(folderId = "child", isHidden = true))

            repository.setFolderHidden("parent", true)
            repository.setFilesHidden(selection, true)

            assertTrue(repository.fileIds(FileQuerySpec()).isEmpty())
            assertEquals(listOf("parent"), repository.observeHiddenFolders().first().map { it.id })
            val hidden = FileQuerySpec(showHidden = true, hiddenOnly = true)
            assertEquals(selection, repository.fileIds(hidden))

            repository.setFilesHidden(selection, false)
            repository.setFolderHidden("parent", false)

            assertEquals(selection, repository.fileIds(FileQuerySpec(filterByFolder = true)))
            val child = FileQuerySpec(filterByFolder = true, folderId = "child")
            assertEquals(listOf("nested"), repository.fileIds(child))
            assertEquals(nested, database.fileDao().byId("nested"))
            assertEquals("parent", folders.byId("child")!!.parentId)
            assertTrue(repository.observeHiddenFolders().first().isEmpty())
            assertEquals(listOf("private"), repository.fileIds(hidden))
            assertTrue(database.fileDao().byId("first")!!.pendingPublish)
            assertTrue(folders.byId("parent")!!.pendingPublish)
        }

    private fun row(id: String, messageId: Long) = FileEntity(
        id = id,
        folderId = null,
        name = "$id.jpg",
        sizeBytes = 10,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = null,
        contentHash = null,
        chatId = TEST_CHAT,
        messageId = messageId,
        remoteFileId = "remote-$id",
        remoteUniqueId = "unique-$id",
        backupState = BackupState.BACKED_UP,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )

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
}
