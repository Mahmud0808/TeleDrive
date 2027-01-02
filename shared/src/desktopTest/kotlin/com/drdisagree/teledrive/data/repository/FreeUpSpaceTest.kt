package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.files.FileImporter
import com.drdisagree.teledrive.core.files.LocalCleanup
import com.drdisagree.teledrive.core.files.LocalCopyDeleter
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeUpSpaceTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val files = database.fileDao()
    private val workDir: File = Files.createTempDirectory("free-up-space").toFile()
    private val repository = repository()

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
    }

    @Test
    fun `freeing up space keeps a split file with missing parts`() = runBlocking {
        val source = stored(partCount = PARTS, sentParts = 1)

        assertEquals(0L, files.observeReclaimableBytes(TEST_CHAT).first())
        repository.freeUpSpace()

        assertKept(source)
    }

    @Test
    fun `freeing up space removes a split file once every part is sent`() = runBlocking {
        val source = stored(partCount = PARTS, sentParts = PARTS)

        assertEquals(source.length(), files.observeReclaimableBytes(TEST_CHAT).first())
        repository.freeUpSpace()

        assertRemoved(source)
    }

    @Test
    fun `freeing up space removes a file sent as one message`() = runBlocking {
        val source = stored(partCount = 0, sentParts = 0)

        repository.freeUpSpace()

        assertRemoved(source)
    }

    @Test
    fun `picking a split file with missing parts keeps its local copy`() = runBlocking {
        val source = stored(partCount = PARTS, sentParts = 1)

        repository.deleteLocalCopy(listOf(ID))

        assertKept(source)
    }

    @Test
    fun `an imported split file with missing parts survives the startup cleanup`() = runBlocking {
        val source = stored(partCount = PARTS, sentParts = 1)

        repository.sweepImportOrphans()

        assertKept(source)
    }

    @Test
    fun `an imported file that was fully sent is cleaned up at startup`() = runBlocking {
        val source = stored(partCount = PARTS, sentParts = PARTS)

        repository.sweepImportOrphans()

        assertRemoved(source)
    }

    private suspend fun assertKept(source: File) {
        assertTrue(source.exists())
        assertEquals(source.absolutePath, files.byId(ID)!!.localPath)
    }

    private suspend fun assertRemoved(source: File) {
        assertFalse(source.exists())
        assertNull(files.byId(ID)!!.localPath)
    }

    private suspend fun stored(partCount: Int, sentParts: Int): File {
        val source = File(workDir, "movie.mkv").apply { writeText("frames") }

        files.upsert(
            FileEntity(
                id = ID,
                folderId = null,
                name = source.name,
                sizeBytes = source.length(),
                mimeType = "video/x-matroska",
                category = FileCategory.VIDEO,
                localPath = source.absolutePath,
                contentHash = null,
                chatId = TEST_CHAT,
                messageId = 1,
                remoteFileId = "remote",
                remoteUniqueId = "unique",
                backupState = BackupState.BACKED_UP,
                createdAt = 1,
                modifiedAt = 1,
                addedAt = 1,
                partCount = partCount
            )
        )

        repeat(sentParts) { index ->
            database.filePartDao().upsert(
                FilePartEntity(
                    fileId = ID,
                    partIndex = index,
                    chatId = TEST_CHAT,
                    messageId = index + 1L,
                    remoteFileId = "remote-$index",
                    remoteUniqueId = "unique-$index",
                    plainOffset = index.toLong(),
                    plainSize = 1,
                    storedSize = 1,
                    uploadedAt = 1
                )
            )
        }

        return source
    }

    private fun repository() = FileRepositoryImpl(
        fileDao = files,
        folderDao = database.folderDao(),
        publishScheduler = harness.scheduler,
        localCopyDeleter = object : LocalCopyDeleter {
            override fun delete(paths: List<String>) = LocalCleanup(paths.count { File(it).delete() })

            override fun needsUserConsent() = false

            override fun isGone(path: String) = !File(path).exists()
        },
        telegramClient = harness.telegram,
        manifestCodec = harness.codec,
        folderPathResolver = harness.folderPaths,
        activeChannel = harness.activeChannel,
        noteStore = harness.noteStore,
        streamCrypto = StreamCrypto(),
        driveKeys = testDriveKeys(),
        settingsRepository = harness.settings,
        fileImporter = object : FileImporter by unused() {
            override fun isStaged(path: String) = true

            override fun sweepOrphans(referencedPaths: Set<String>) = Unit
        },
        mediaMetadataExtractor = unused(),
        downloadWriter = unused(),
        transferRepository = unused()
    )

    private companion object {
        const val ID = "movie"
        const val PARTS = 2
    }
}
