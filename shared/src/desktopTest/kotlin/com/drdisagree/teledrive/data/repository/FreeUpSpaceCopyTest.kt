package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.core.files.FileCopyFinder
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.files.LocalCleanup
import com.drdisagree.teledrive.core.files.LocalCopyDeleter
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeUpSpaceCopyTest {

    private val harness = SyncHarness()
    private val files = harness.database.fileDao()
    private val photos: File = Files.createTempDirectory("photos").toFile()
    private val downloads: File = Files.createTempDirectory("downloads").toFile()
    private val repository = repository()

    @After
    fun tearDown() {
        harness.close()
        photos.deleteRecursively()
        downloads.deleteRecursively()
    }

    @Test
    fun `the downloaded copy takes over when the original is removed`() = runBlocking {
        val original = file(photos, "a.jpg")
        val copy = file(downloads, "a.jpg")
        store("first", original)

        repository.deleteLocalCopy(listOf("first"))

        assertFalse(original.exists())
        assertTrue(copy.exists())
        assertEquals(copy.absolutePath, linkOf("first"))
    }

    @Test
    fun `freeing up space again removes the copy that took over`() = runBlocking {
        store("first", file(photos, "a.jpg"))
        val copy = file(downloads, "a.jpg")

        repeat(2) { repository.deleteLocalCopy(listOf("first")) }

        assertFalse(copy.exists())
        assertNull(linkOf("first"))
    }

    @Test
    fun `a copy that belongs to another file is left alone`() = runBlocking {
        val other = file(downloads, "a.jpg")
        store("first", file(photos, "a.jpg"))
        store("second", other)

        repository.deleteLocalCopy(listOf("first"))

        assertNull(linkOf("first"))
        assertEquals(other.absolutePath, linkOf("second"))
    }

    @Test
    fun `a file with the same name but other content is not linked`() = runBlocking {
        store("first", file(photos, "a.jpg"))
        file(downloads, "a.jpg", content = "others")

        repository.deleteLocalCopy(listOf("first"))

        assertNull(linkOf("first"))
    }

    private suspend fun linkOf(id: String) = files.byId(id)!!.localPath

    private fun file(directory: File, name: String, content: String = "pixels") =
        File(directory, name).apply { writeText(content) }

    private suspend fun store(id: String, source: File) = files.upsert(
        FileEntity(
            id = id,
            folderId = null,
            name = source.name,
            sizeBytes = source.length(),
            mimeType = "image/jpeg",
            category = FileCategory.IMAGE,
            localPath = source.absolutePath,
            contentHash = Hashing.sha256(source),
            chatId = TEST_CHAT,
            messageId = 1,
            remoteFileId = "remote-$id",
            remoteUniqueId = "unique-$id",
            backupState = BackupState.BACKED_UP,
            createdAt = 1,
            modifiedAt = 1,
            addedAt = 1
        )
    )

    private fun repository() = FileRepositoryImpl(
        fileDao = files,
        folderDao = harness.database.folderDao(),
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
        fileImporter = unused(),
        mediaMetadataExtractor = unused(),
        downloadWriter = object : DownloadWriter by unused() {
            override fun findCopy(
                fileName: String,
                folderPath: String?,
                sizeBytes: Long,
                contentHash: String
            ) = FileCopyFinder.find(downloads, fileName, sizeBytes, contentHash)
        },
        transferRepository = unused()
    )
}
