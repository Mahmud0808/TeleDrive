package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.repository.FileManifestPublisher
import com.drdisagree.teledrive.data.repository.SyncHarness
import com.drdisagree.teledrive.data.repository.TEST_CHAT
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PreviewUploaderTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val telegram = harness.telegram
    private val workDir: File = Files.createTempDirectory("preview").toFile()
    private val thumbnail = File(workDir, "thumb.jpg").apply { writeText("jpeg") }

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
    }

    @Test
    fun `replacing an apk swaps its icon and deletes the old one`() = runBlocking {
        insert("f1", "app.apk", "application/vnd.android.package-archive", icon = "old:500")

        uploader().attach("f1", TEST_CHAT, encrypt = false, thumbnail.absolutePath, "old:500")

        val icon = database.fileDao().byId("f1")?.iconFileId
        assertTrue(icon != null && icon != "old:500")
        assertTrue(500L in telegram.deletedMessages)
        assertTrue(10L in telegram.editedCaptions)
    }

    @Test
    fun `replacing a file keeps an icon that a copy still uses`() = runBlocking {
        insert("f1", "a.pdf", "application/pdf", icon = "old:500")
        insert("f2", "a (1).pdf", "application/pdf", icon = "old:500", messageId = 11)

        uploader().attach("f1", TEST_CHAT, encrypt = false, thumbnail.absolutePath, "old:500")

        assertNull(database.fileDao().byId("f1")?.iconFileId)
        assertEquals("old:500", database.fileDao().byId("f2")?.iconFileId)
        assertFalse(500L in telegram.deletedMessages)
    }

    @Test
    fun `plain non apk files get no separate icon`() = runBlocking {
        insert("f1", "a.pdf", "application/pdf", icon = null)

        uploader().attach("f1", TEST_CHAT, encrypt = false, thumbnail.absolutePath, null)

        assertNull(database.fileDao().byId("f1")?.iconFileId)
        assertTrue(telegram.uploads.isEmpty())
    }

    private fun uploader() = PreviewUploader(
        telegramClient = telegram,
        driveKeys = testDriveKeys(),
        streamCrypto = StreamCrypto(),
        thumbnailStore = unused(),
        storagePaths = harness.storagePaths,
        fileDao = database.fileDao(),
        thumbnailDao = database.thumbnailDao(),
        thumbnailMemoryCache = unused(),
        manifestPublisher = FileManifestPublisher(
            telegramClient = telegram,
            manifestCodec = harness.codec,
            folderPathResolver = harness.folderPaths,
            filePartDao = database.filePartDao(),
            captionOverrideDao = database.captionOverrideDao()
        )
    )

    private suspend fun insert(
        id: String,
        name: String,
        mimeType: String,
        icon: String?,
        messageId: Long = 10
    ) {
        database.fileDao().upsert(
            FileEntity(
                id = id,
                folderId = null,
                name = name,
                sizeBytes = 4,
                mimeType = mimeType,
                category = FileCategory.fromMimeType(mimeType),
                localPath = null,
                contentHash = null,
                chatId = TEST_CHAT,
                messageId = messageId,
                remoteFileId = "r$id",
                remoteUniqueId = "u$id",
                backupState = BackupState.BACKED_UP,
                iconFileId = icon,
                createdAt = 1,
                modifiedAt = 1,
                addedAt = 1
            )
        )
    }
}
