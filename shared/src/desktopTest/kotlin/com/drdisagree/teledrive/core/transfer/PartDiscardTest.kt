package com.drdisagree.teledrive.core.transfer

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.repository.CountingScheduler
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartDiscardTest {

    private val dbFile = File.createTempFile("teledrive-parts", ".db")
    private val database: TeleDriveDatabase = Room.databaseBuilder<TeleDriveDatabase>(name = dbFile.absolutePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
    private val scheduler = CountingScheduler()
    private val workDir: File = Files.createTempDirectory("part-discard").toFile()

    @After
    fun tearDown() {
        database.close()
        dbFile.delete()
        workDir.deleteRecursively()
    }

    @Test
    fun `parts that cannot be deleted now are queued for later`() = runBlocking {
        database.filePartDao().upsert(part(index = 0, messageId = 11))
        database.filePartDao().upsert(part(index = 1, messageId = 12))

        uploader(deleteFails = true).discardParts("file")

        val pending = database.pendingDeleteDao().oldest(10)
        assertEquals(listOf(11L, 12L), pending.map { it.messageId }.sorted())
        assertTrue(database.filePartDao().partsOf("file").isEmpty())
        assertEquals(1, scheduler.kicks)
    }

    @Test
    fun `deleted parts leave nothing queued`() = runBlocking {
        database.filePartDao().upsert(part(index = 0, messageId = 11))

        uploader(deleteFails = false).discardParts("file")

        assertTrue(database.pendingDeleteDao().oldest(10).isEmpty())
        assertTrue(database.filePartDao().partsOf("file").isEmpty())
        assertEquals(0, scheduler.kicks)
    }

    private fun uploader(deleteFails: Boolean): PartUploader {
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
            telegramClient = object : TelegramClient by unused() {
                override suspend fun deleteMessages(chatId: Long, messageIds: List<Long>) {
                    if (deleteFails) throw TelegramException(NETWORK_ERROR, "offline")
                }
            },
            filePartDao = database.filePartDao(),
            manifestCodec = ManifestCodec(StreamCrypto(), testDriveKeys()),
            streamCrypto = StreamCrypto(),
            driveKeys = testDriveKeys(),
            thumbnailStore = unused(),
            dispatchers = dispatchers,
            pendingDeleteDao = database.pendingDeleteDao(),
            publishScheduler = scheduler
        )
    }

    private fun part(index: Int, messageId: Long) = FilePartEntity(
        fileId = "file",
        partIndex = index,
        chatId = CHAT,
        messageId = messageId,
        remoteFileId = "r$messageId",
        remoteUniqueId = "u$messageId",
        plainOffset = index * 10L,
        plainSize = 10,
        storedSize = 10,
        uploadedAt = 1
    )

    private companion object {
        const val CHAT = -100L
        const val NETWORK_ERROR = 500
    }
}
