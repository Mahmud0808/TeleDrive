package com.drdisagree.teledrive.core.transfer

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartResumeTest {

    private val dbFile = File.createTempFile("teledrive-resume", ".db")
    private val database: TeleDriveDatabase = Room.databaseBuilder<TeleDriveDatabase>(name = dbFile.absolutePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
    private val workDir: File = Files.createTempDirectory("resume").toFile()
    private val source = File(workDir, "big.bin").apply { writeBytes(ByteArray(64) { 3 }) }
    private val uploads = mutableListOf<String>()
    private val deleted = mutableListOf<Long>()

    @After
    fun tearDown() {
        database.close()
        dbFile.delete()
        workDir.deleteRecursively()
    }

    @Test
    fun `a part uploaded before the source changed is sent again`() = runBlocking {
        database.filePartDao().upsert(part(size = 64, uploadedAt = source.lastModified() - 1_000))

        val parts = completedParts(entity(messageId = null))

        assertEquals(listOf(OLD_MESSAGE), deleted)
        assertEquals(1, uploads.size)
        assertEquals(NEW_MESSAGE, parts.single().messageId)
    }

    @Test
    fun `a part whose size no longer matches the source is sent again`() = runBlocking {
        database.filePartDao().upsert(part(size = 50, uploadedAt = source.lastModified() + 1_000))

        val parts = completedParts(entity(messageId = null))

        assertEquals(listOf(OLD_MESSAGE), deleted)
        assertEquals(NEW_MESSAGE, parts.single().messageId)
    }

    @Test
    fun `a part uploaded after the source last changed is kept`() = runBlocking {
        database.filePartDao().upsert(part(size = 64, uploadedAt = source.lastModified() + 1_000))

        val parts = completedParts(entity(messageId = null))

        assertTrue(deleted.isEmpty())
        assertTrue(uploads.isEmpty())
        assertEquals(OLD_MESSAGE, parts.single().messageId)
    }

    @Test
    fun `parts of a file already in the channel are never discarded`() = runBlocking {
        database.filePartDao().upsert(part(size = 64, uploadedAt = source.lastModified() - 1_000))

        val parts = completedParts(entity(messageId = OLD_MESSAGE))

        assertTrue(deleted.isEmpty())
        assertEquals(OLD_MESSAGE, parts.single().messageId)
    }

    @Test
    fun `a rate limited part keeps its scratch file and reuses it on retry`() = runBlocking {
        val scratch = File(workDir, "parts/$FILE.0.part")
        val sidecar = File(workDir, "parts/$FILE.0.part.sha256")
        var attempt = 0
        var firstScratchModified = 0L

        val telegram = object : TelegramClient by unused() {
            override fun uploadDocument(
                chatId: Long,
                localPath: String,
                fileName: String,
                mimeType: String,
                caption: String,
                thumbnailPath: String?
            ): Flow<TelegramUploadEvent> = flow {
                attempt++
                if (attempt == 1) {
                    firstScratchModified = File(localPath).lastModified()
                    throw TelegramException.from(429, "Too Many Requests: retry after 15")
                }
                assertEquals(firstScratchModified, File(localPath).lastModified())
                emit(
                    TelegramUploadEvent.Completed(
                        RemoteDocument(
                            chatId = chatId,
                            messageId = NEW_MESSAGE,
                            remoteFileId = "r$NEW_MESSAGE",
                            uniqueFileId = "u$NEW_MESSAGE",
                            fileName = fileName,
                            mimeType = mimeType,
                            sizeBytes = File(localPath).length(),
                            caption = caption,
                            dateSeconds = 1
                        )
                    )
                )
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

        val uploader = PartUploader(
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

        val failed = runCatching {
            uploader.upload(entity(messageId = null), source, CHAT, manifest(), encrypt = false)
                .toList()
        }.exceptionOrNull()

        assertTrue(failed is TelegramException && failed.isRateLimit)
        assertTrue("scratch part should be kept on 429 rate limit", scratch.isFile)
        assertTrue("scratch sidecar should be kept on 429 rate limit", sidecar.isFile)
        assertEquals(source.length(), scratch.length())

        val parts = uploader.upload(entity(messageId = null), source, CHAT, manifest(), encrypt = false)
            .toList()
            .filterIsInstance<PartUploadEvent.Completed>()
            .single()
            .parts

        assertEquals(2, attempt)
        assertEquals(NEW_MESSAGE, parts.single().messageId)
        assertFalse("scratch part should be deleted after successful upload", scratch.exists())
        assertFalse("scratch sidecar should be deleted after successful upload", sidecar.exists())
    }

    private suspend fun completedParts(entity: FileEntity): List<FilePartEntity> =
        uploader().upload(entity, source, CHAT, manifest(), encrypt = false)
            .toList()
            .filterIsInstance<PartUploadEvent.Completed>()
            .single()
            .parts

    private fun uploader(): PartUploader {
        val telegram = object : TelegramClient by unused() {
            override fun uploadDocument(
                chatId: Long,
                localPath: String,
                fileName: String,
                mimeType: String,
                caption: String,
                thumbnailPath: String?
            ): Flow<TelegramUploadEvent> {
                uploads += fileName

                return flowOf(
                    TelegramUploadEvent.Completed(
                        RemoteDocument(
                            chatId = chatId,
                            messageId = NEW_MESSAGE,
                            remoteFileId = "r$NEW_MESSAGE",
                            uniqueFileId = "u$NEW_MESSAGE",
                            fileName = fileName,
                            mimeType = mimeType,
                            sizeBytes = File(localPath).length(),
                            caption = caption,
                            dateSeconds = 1
                        )
                    )
                )
            }

            override suspend fun deleteMessages(chatId: Long, messageIds: List<Long>) {
                deleted += messageIds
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

    private fun manifest() = RemoteFileManifest(
        fileId = FILE,
        name = "big.bin",
        folderPath = "",
        mimeType = "application/octet-stream",
        sizeBytes = source.length(),
        createdAt = 1,
        modifiedAt = 1
    )

    private fun entity(messageId: Long?) = FileEntity(
        id = FILE,
        folderId = null,
        name = "big.bin",
        sizeBytes = source.length(),
        mimeType = "application/octet-stream",
        category = FileCategory.OTHER,
        localPath = source.absolutePath,
        contentHash = null,
        chatId = CHAT,
        messageId = messageId,
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.UPLOADING,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )

    private fun part(size: Long, uploadedAt: Long) = FilePartEntity(
        fileId = FILE,
        partIndex = 0,
        chatId = CHAT,
        messageId = OLD_MESSAGE,
        remoteFileId = "r$OLD_MESSAGE",
        remoteUniqueId = "u$OLD_MESSAGE",
        plainOffset = 0,
        plainSize = size,
        storedSize = size,
        uploadedAt = uploadedAt
    )

    private companion object {
        const val FILE = "f1"
        const val CHAT = -100L
        const val OLD_MESSAGE = 10L
        const val NEW_MESSAGE = 20L
    }
}
