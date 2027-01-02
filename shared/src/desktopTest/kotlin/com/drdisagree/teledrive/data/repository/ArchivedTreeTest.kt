package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class ArchivedTreeTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val repository = repository()

    @After
    fun tearDown() = harness.close()

    private suspend fun addFolder(
        id: String,
        parentId: String? = null,
        archived: Boolean = false,
        chatId: Long = TEST_CHAT
    ) = database.folderDao().upsert(
        FolderEntity(id, chatId, parentId, id, createdAt = 1, modifiedAt = 1, isArchived = archived)
    )

    @Test
    fun `folders inside an archived folder count as archived`() = runBlocking {
        addFolder("archived", archived = true)
        addFolder("inside", parentId = "archived")
        addFolder("deeper", parentId = "inside")
        addFolder("plain")
        addFolder("elsewhere", archived = true, chatId = TEST_CHAT - 1)

        assertEquals(setOf("archived", "inside", "deeper"), repository.observeArchivedTreeIds().first())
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
}
