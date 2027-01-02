package com.drdisagree.teledrive.core.transfer

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.data.repository.CountingScheduler
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartScratchReuseTest {

    private val dbFile = File.createTempFile("teledrive-scratch", ".db")
    private val database: TeleDriveDatabase = Room.databaseBuilder<TeleDriveDatabase>(name = dbFile.absolutePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
    private val workDir: File = Files.createTempDirectory("scratch-reuse").toFile()
    private val source = File(workDir, "big.bin").apply { writeBytes(ByteArray(64) { 3 }) }

    @After
    fun tearDown() {
        database.close()
        dbFile.delete()
        workDir.deleteRecursively()
    }

    @Test
    fun `a rate limited scratch file is rewritten when source content changes with older date`() = runBlocking {
        val scratch = File(workDir, "parts/$FILE.0.part")
        val sidecar = File(workDir, "parts/$FILE.0.part.sha256")
        val replacement = ByteArray(source.length().toInt()) { 9 }
        var attempt = 0
        var uploadedBytes = ByteArray(0)

        val uploader = uploader { chatId, localPath, fileName, mimeType, caption ->
            attempt++
            if (attempt == 1) {
                throw TelegramException.from(RATE_LIMIT, "Too Many Requests: retry after 15")
            }
            uploadedBytes = File(localPath).readBytes()
            remoteDoc(chatId, fileName, mimeType, uploadedBytes.size.toLong(), caption)
        }

        val olderTimestamp = source.lastModified() - 60_000L
        val failed = runCatching {
            uploader.upload(entity(), source, CHAT, manifest(), encrypt = false).toList()
        }.exceptionOrNull()

        assertTrue(failed is TelegramException && failed.isRateLimit)
        assertTrue(scratch.isFile)
        assertTrue(sidecar.isFile)

        source.writeBytes(replacement)
        source.setLastModified(olderTimestamp)

        val parts = uploader.upload(entity(), source, CHAT, manifest(), encrypt = false)
            .toList()
            .filterIsInstance<PartUploadEvent.Completed>()
            .single()
            .parts

        assertEquals(2, attempt)
        assertTrue("rebuilt scratch should contain the new file bytes", replacement.contentEquals(uploadedBytes))
        assertEquals(NEW_MESSAGE, parts.single().messageId)
        assertFalse(scratch.exists())
        assertFalse(sidecar.exists())
    }

    @Test
    fun `a reused part still counts towards the content hash`() = runBlocking {
        assertEquals(Hashing.sha256(source), hashAfterRateLimit { })
    }

    @Test
    fun `a rebuilt part is hashed once`() = runBlocking {
        val hash = hashAfterRateLimit { source.writeBytes(ByteArray(source.length().toInt()) { 9 }) }

        assertEquals(Hashing.sha256(source), hash)
    }

    @Test
    fun `a part is idle only while it is not being sent`() = runBlocking {
        lateinit var uploader: PartUploader
        var idleWhileSending: Set<String>? = null
        uploader = uploader { _, _, _, _, _ ->
            idleWhileSending = runBlocking { uploader.idleScratchFileIds() }
            throw TelegramException.from(RATE_LIMIT, "Too Many Requests: retry after 15")
        }

        runCatching { uploader.upload(entity(), source, CHAT, manifest(), encrypt = false).toList() }

        assertEquals(emptySet<String>(), idleWhileSending)
        assertEquals(setOf(FILE), uploader.idleScratchFileIds())
    }

    private suspend fun hashAfterRateLimit(beforeRetry: () -> Unit): String? {
        var attempt = 0
        val uploader = uploader { chatId, localPath, fileName, mimeType, caption ->
            if (++attempt == 1) throw TelegramException.from(RATE_LIMIT, "Too Many Requests: retry after 15")
            remoteDoc(chatId, fileName, mimeType, File(localPath).length(), caption)
        }

        runCatching { uploader.upload(entity(), source, CHAT, manifest(), encrypt = false).toList() }
        beforeRetry()

        return uploader.upload(entity(), source, CHAT, manifest(), encrypt = false)
            .toList()
            .filterIsInstance<PartUploadEvent.Completed>()
            .single()
            .contentHash
    }

    private fun uploader(
        onUpload: (Long, String, String, String, String) -> RemoteDocument
    ): PartUploader {
        val telegram = object : TelegramClient by unused() {
            override fun uploadDocument(
                chatId: Long,
                localPath: String,
                fileName: String,
                mimeType: String,
                caption: String,
                thumbnailPath: String?
            ): Flow<TelegramUploadEvent> = flow {
                emit(TelegramUploadEvent.Completed(onUpload(chatId, localPath, fileName, mimeType, caption)))
            }
        }
        val paths = object : AppStoragePaths by unused() {
            override val cacheDir: File = workDir
        }
        val dispatchers = object : DispatcherProvider {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
        }
        return PartUploader(
            storagePaths = paths,
            telegramClient = telegram,
            filePartDao = database.filePartDao(),
            manifestCodec = ManifestCodec(StreamCrypto(), testDriveKeys()),
            streamCrypto = StreamCrypto(),
            driveKeys = testDriveKeys(),
            thumbnailStore = unused(),
            dispatchers = dispatchers,
            pendingDeleteDao = database.pendingDeleteDao(),
            publishScheduler = CountingScheduler()
        )
    }

    private fun remoteDoc(chatId: Long, fileName: String, mimeType: String, sizeBytes: Long, caption: String) =
        RemoteDocument(
            chatId = chatId,
            messageId = NEW_MESSAGE,
            remoteFileId = "r$NEW_MESSAGE",
            uniqueFileId = "u$NEW_MESSAGE",
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            caption = caption,
            dateSeconds = 1
        )

    private fun manifest() = RemoteFileManifest(
        fileId = FILE,
        name = "big.bin",
        folderPath = "",
        mimeType = "application/octet-stream",
        sizeBytes = source.length(),
        createdAt = 1,
        modifiedAt = 1
    )

    private fun entity() = FileEntity(
        id = FILE,
        folderId = null,
        name = "big.bin",
        sizeBytes = source.length(),
        mimeType = "application/octet-stream",
        category = FileCategory.OTHER,
        localPath = source.absolutePath,
        contentHash = null,
        chatId = CHAT,
        messageId = null,
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.UPLOADING,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )

    private companion object {
        const val FILE = "f1"
        const val CHAT = -100L
        const val NEW_MESSAGE = 20L
        const val RATE_LIMIT = 429
    }
}
