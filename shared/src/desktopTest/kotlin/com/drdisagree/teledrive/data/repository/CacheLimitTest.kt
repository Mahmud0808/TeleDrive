package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.entity.CacheEntryEntity
import com.drdisagree.teledrive.data.local.entity.CacheEntryType
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheLimitTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val workDir: File = Files.createTempDirectory("cache-limit").toFile()
    private val trims = mutableListOf<Long>()
    private var diskBytes = 0L

    private val telegram = object : TelegramClient by unused() {
        override suspend fun trimDownloadedFiles(maxBytes: Long) {
            trims += maxBytes
        }
    }

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
    }

    @Test
    fun `going over the limit trims Telegram's files down to it`() = runBlocking {
        repository().enforceLimit(LIMIT)

        assertEquals(listOf(LIMIT), trims)
    }

    @Test
    fun `staying under the limit trims nothing`() = runBlocking {
        repository().enforceLimit(TELEGRAM_BYTES)

        assertTrue(trims.isEmpty())
    }

    @Test
    fun `low storage trims Telegram's files even under the limit`() = runBlocking {
        diskBytes = Long.MAX_VALUE

        repository().enforceLimit(TELEGRAM_BYTES)

        assertEquals(listOf(0L), trims)
    }

    @Test
    fun `a started download keeps Telegram's files without costing previews`() = runBlocking {
        transfer(TransferState.PAUSED, transferredBytes = 1)

        val preview = preview()

        repository().enforceLimit(LIMIT)

        assertTrue(trims.isEmpty())
        assertTrue(preview.exists())
    }

    @Test
    fun `only an unfinished download still needs the remote file`() = runBlocking {
        val transfers = database.transferDao()
        database.filePartDao().upsert(part())
        assertFalse(transfers.hasUnfinishedDownload("part"))

        transfer(TransferState.QUEUED)
        assertTrue(transfers.hasUnfinishedDownload("part"))
        assertFalse(transfers.hasUnfinishedDownload("other"))
        assertFalse(transfers.hasStartedDownload())

        transfer(TransferState.COMPLETED, transferredBytes = 1)
        assertFalse(transfers.hasUnfinishedDownload("part"))
        assertFalse(transfers.hasStartedDownload())
    }

    @Test
    fun `a replacement needs the remote file like any download`() = runBlocking {
        val transfers = database.transferDao()
        database.filePartDao().upsert(part())
        transfer(TransferState.QUEUED, transferredBytes = 1, type = TransferType.REPLACE)

        assertTrue(transfers.hasUnfinishedDownload("part"))
        assertTrue(transfers.hasStartedDownload())
        assertEquals(listOf(TransferType.REPLACE), transfers.observeActiveDownloads().first().map { it.type })
    }

    private suspend fun preview(): File {
        val file = File(workDir, "preview.bin").apply { writeBytes(ByteArray(1)) }
        database.cacheDao().upsert(
            CacheEntryEntity(
                path = file.absolutePath,
                fileId = null,
                type = CacheEntryType.PREVIEW,
                sizeBytes = 1,
                encrypted = false,
                createdAt = 1,
                lastAccessAt = 1
            )
        )

        return file
    }

    private fun part() = FilePartEntity(
        fileId = "f1",
        partIndex = 0,
        chatId = 1,
        messageId = 1,
        remoteFileId = "part",
        remoteUniqueId = null,
        plainOffset = 0,
        plainSize = 1,
        storedSize = 1,
        uploadedAt = 1
    )

    private suspend fun transfer(
        state: TransferState,
        transferredBytes: Long = 0,
        type: TransferType = TransferType.DOWNLOAD
    ) {
        database.transferDao().upsert(
            TransferEntity(
                id = "t1",
                type = type,
                fileId = "f1",
                displayName = "f1",
                localPath = null,
                chatId = 1,
                messageId = null,
                remoteFileId = null,
                sizeBytes = 1,
                transferredBytes = transferredBytes,
                state = state,
                createdAt = 1,
                updatedAt = 1
            )
        )
    }

    private fun repository(): CacheRepositoryImpl {
        File(workDir, "tdlib/files/videos/v.mp4").apply {
            parentFile.mkdirs()
            writeBytes(ByteArray(TELEGRAM_BYTES.toInt()))
        }

        val paths = object : AppStoragePaths by unused() {
            override val cacheDir: File = workDir

            override val filesDir: File = object : File(workDir.path) {
                override fun getTotalSpace(): Long = diskBytes

                override fun getUsableSpace(): Long = 0
            }
        }

        return CacheRepositoryImpl(
            storagePaths = paths,
            telegramClient = telegram,
            cacheDao = database.cacheDao(),
            transferDao = database.transferDao(),
            thumbnailDao = database.thumbnailDao(),
            storageInspector = StorageInspector(paths),
            thumbnailMemoryCache = unused()
        )
    }

    private companion object {
        const val TELEGRAM_BYTES = 100L
        const val LIMIT = 40L
    }
}
