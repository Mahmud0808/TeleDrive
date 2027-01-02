package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OfflineFolderMoveTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val downloads = mutableListOf<String>()

    private val transfers = object : TransferRepository by unused() {
        override suspend fun enqueueDownload(fileId: String, priority: Int): AppResult<String> {
            downloads += fileId
            return AppResult.Success(fileId)
        }
    }

    private val telegram = object : TelegramClient by harness.telegram {
        override suspend fun copyDocument(
            chatId: Long,
            remoteFileId: String,
            fileName: String,
            mimeType: String,
            caption: String
        ) = RemoteDocument(
            chatId = chatId,
            messageId = COPIED_MESSAGE,
            remoteFileId = "copied",
            uniqueFileId = "copied",
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = 10,
            caption = caption,
            dateSeconds = 1
        )
    }

    private val repository = repository()

    @Before
    fun addFolders() = runBlocking {
        database.folderDao().upsert(folder("offline", null).copy(isAvailableOffline = true))
        database.folderDao().upsert(folder("inside", "offline"))
        database.folderDao().upsert(folder("normal", null))
    }

    @After
    fun tearDown() = harness.close()

    @Test
    fun `a file moved into an offline folder is downloaded`() = runBlocking {
        add("a", "b")

        repository.moveFiles(listOf("a"), "offline")
        repository.moveFiles(listOf("b"), "inside")

        assertEquals(listOf("a", "b"), downloads)
    }

    @Test
    fun `files already on the device or not uploaded yet are not downloaded`() = runBlocking {
        database.fileDao().upsert(file("local", 1).copy(localPath = "/downloads/local.jpg"))
        database.fileDao().upsert(file("waiting", 2).copy(messageId = null, remoteFileId = null))

        repository.moveFiles(listOf("local", "waiting"), "offline")

        assertTrue(downloads.isEmpty())
    }

    @Test
    fun `moving anywhere else downloads nothing`() = runBlocking {
        add("a")

        repository.moveFiles(listOf("a"), "normal")
        repository.moveFiles(listOf("a"), null)

        assertTrue(downloads.isEmpty())
    }

    @Test
    fun `a moved folder brings everything inside it`() = runBlocking {
        database.folderDao().upsert(folder("nested", "normal"))
        database.fileDao().upsert(file("top", 1).copy(folderId = "normal"))
        database.fileDao().upsert(file("deep", 2).copy(folderId = "nested"))
        add("elsewhere")

        repository.moveFolder("normal", "offline")

        assertEquals(setOf("top", "deep"), downloads.toSet())
    }

    @Test
    fun `a copy is downloaded and the original is left alone`() = runBlocking {
        add("a")

        assertEquals(AppResult.Success(1), repository.copyFiles(listOf("a"), "offline"))

        val copy = database.fileDao().filesInFolder("offline", TEST_CHAT).single()
        assertEquals(listOf(copy.id), downloads)
    }

    private suspend fun add(vararg ids: String) =
        ids.forEachIndexed { index, id -> database.fileDao().upsert(file(id, index + FIRST_MESSAGE)) }

    private fun folder(id: String, parentId: String?) =
        FolderEntity(id, TEST_CHAT, parentId, id, createdAt = 1, modifiedAt = 2)

    private fun file(id: String, messageId: Long) = FileEntity(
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
        telegramClient = telegram,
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
        transferRepository = transfers
    )

    private companion object {
        const val FIRST_MESSAGE = 10L
        const val COPIED_MESSAGE = 99L
    }
}
