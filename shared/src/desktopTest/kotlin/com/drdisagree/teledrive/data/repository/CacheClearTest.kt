package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.media.ThumbnailMemoryCache
import com.drdisagree.teledrive.data.local.entity.CacheEntryEntity
import com.drdisagree.teledrive.data.local.entity.CacheEntryType
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheClearTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val workDir: File = Files.createTempDirectory("cache-clear").toFile()
    private val staged = File(workDir, "staging/f1.tde").apply {
        parentFile.mkdirs()
        writeBytes(ByteArray(8))
    }

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
    }

    @Test
    fun `clearing temp files keeps the staging files of a running transfer`() = runBlocking {
        transfer(TransferState.RUNNING)

        repository().clearTemp()

        assertTrue(staged.isFile)
    }

    @Test
    fun `clearing temp files with nothing running removes staging files`() = runBlocking {
        transfer(TransferState.QUEUED)

        repository().clearTemp()

        assertFalse(staged.exists())
    }

    @Test
    fun `a cache file that cannot be deleted keeps its row and the rest is still trimmed`() = runBlocking {
        val stuck = File(workDir, "stuck").apply {
            mkdirs()
            File(this, "inside").writeBytes(ByteArray(1))
        }
        val loose = File(workDir, "loose.bin").apply { writeBytes(ByteArray(8)) }
        entry(stuck, lastAccessAt = 1)
        entry(loose, lastAccessAt = 2)

        repository().enforceLimit(0)

        assertFalse(loose.exists())
        assertEquals(listOf(stuck.absolutePath), database.cacheDao().leastRecentlyUsed(10).map { it.path })
    }

    private suspend fun entry(file: File, lastAccessAt: Long) {
        database.cacheDao().upsert(
            CacheEntryEntity(
                path = file.absolutePath,
                fileId = null,
                type = CacheEntryType.PREVIEW,
                sizeBytes = 8,
                encrypted = false,
                createdAt = 1,
                lastAccessAt = lastAccessAt
            )
        )
    }

    private suspend fun transfer(state: TransferState) {
        database.transferDao().upsert(
            TransferEntity(
                id = "t1",
                type = TransferType.UPLOAD,
                fileId = "f1",
                displayName = "f1",
                localPath = null,
                chatId = 1,
                messageId = null,
                remoteFileId = null,
                sizeBytes = 8,
                state = state,
                createdAt = 1,
                updatedAt = 1
            )
        )
    }

    private fun repository(): CacheRepositoryImpl {
        val paths = object : AppStoragePaths by unused() {
            override val filesDir: File = workDir
            override val cacheDir: File = workDir
        }

        return CacheRepositoryImpl(
            storagePaths = paths,
            telegramClient = unused(),
            cacheDao = database.cacheDao(),
            transferDao = database.transferDao(),
            thumbnailDao = database.thumbnailDao(),
            storageInspector = StorageInspector(paths),
            thumbnailMemoryCache = object : ThumbnailMemoryCache {
                override fun remove(fileId: String) = Unit
                override fun clear() = Unit
            }
        )
    }
}
