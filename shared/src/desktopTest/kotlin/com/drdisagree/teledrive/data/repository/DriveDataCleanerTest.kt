package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.media.ThumbnailMemoryCache
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.entity.CacheEntryEntity
import com.drdisagree.teledrive.data.local.entity.CacheEntryType
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.PendingDeleteEntity
import com.drdisagree.teledrive.data.local.entity.ThumbnailEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.testing.unused
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveDataCleanerTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val files = database.fileDao()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `thumbnails and previews of the removed drive go and the other drive keeps its own`() = runBlocking {
        file("gone", GONE)
        file("kept", KEPT)
        val goneCache = cached("gone")
        val keptCache = cached("kept")

        harness.driveDataCleaner().clear(GONE)

        assertTrue(goneCache.none { it.exists() })
        assertNull(database.thumbnailDao().byFileId("gone"))
        assertEquals(emptyList<CacheEntryEntity>(), database.cacheDao().byFileId("gone"))
        assertNull(files.byId("gone"))

        assertTrue(keptCache.all { it.exists() })
        assertEquals("kept", database.thumbnailDao().byFileId("kept")?.fileId)
        assertEquals(1, database.cacheDao().byFileId("kept").size)
        assertEquals("kept", files.byId("kept")?.id)
    }

    @Test
    fun `a drive larger than one batch is cleared completely`() = runBlocking {
        val ids = (1..LARGE_DRIVE).map { "f$it" }
        ids.forEach { file(it, GONE) }
        val last = cached(ids.last())
        val forgotten = mutableSetOf<String>()

        harness.driveDataCleaner(
            memoryCache = object : ThumbnailMemoryCache {
                override fun remove(fileId: String) {
                    forgotten += fileId
                }

                override fun clear() = Unit
            }
        ).clear(GONE)

        assertTrue(last.none { it.exists() })
        assertEquals(ids.toSet(), forgotten)
        assertEquals(0, files.fileCount(GONE))
    }

    @Test
    fun `copies the user saved stay and the copies kept inside the app go`() = runBlocking {
        val saved = create(File(harness.storagePaths.cacheDir, "Downloads/photo.jpg"))
        val imported = create(File(harness.storagePaths.filesDir, "imports/import.jpg"))
        val note = create(File(harness.storagePaths.filesDir, "notes/Note.md"))
        file("saved", GONE, saved)
        file("imported", GONE, imported)
        file("note", GONE, note)

        harness.driveDataCleaner().clear(GONE)

        assertTrue(saved.exists())
        assertFalse(imported.exists())
        assertFalse(note.exists())
    }

    @Test
    fun `a copy another drive still uses stays`() = runBlocking {
        val shared = create(File(harness.storagePaths.filesDir, "imports/shared.jpg"))
        file("gone", GONE, shared)
        file("kept", KEPT, shared)

        harness.driveDataCleaner().clear(GONE)

        assertTrue(shared.exists())
    }

    @Test
    fun `only transfers and deletions of the removed drive stop`() = runBlocking {
        transfer("running", GONE, TransferState.RUNNING)
        transfer("done", GONE, TransferState.COMPLETED)
        transfer("other", KEPT, TransferState.QUEUED)

        val deletes = database.pendingDeleteDao()
        deletes.upsertAll(
            listOf(GONE, KEPT).map { PendingDeleteEntity(it, 1, PendingDeleteEntity.NO_FILE) }
        )

        harness.driveDataCleaner().clear(GONE)

        val transfers = database.transferDao()
        assertEquals(TransferState.CANCELLED, transfers.byId("running")?.state)
        assertEquals(TransferState.COMPLETED, transfers.byId("done")?.state)
        assertEquals(TransferState.QUEUED, transfers.byId("other")?.state)

        assertEquals(emptyList<Long>(), deletes.messageIdsIn(GONE))
        assertEquals(listOf(1L), deletes.messageIdsIn(KEPT))
    }

    @Test
    fun `Telegram clears only that drive and a refusal is ignored`() = runBlocking {
        val cleared = mutableListOf<Long>()

        harness.driveDataCleaner(
            telegram = object : TelegramClient by unused() {
                override suspend fun clearDriveDownloads(chatId: Long) {
                    cleared += chatId
                    throw TelegramException(BAD_REQUEST, "Chat not found")
                }
            }
        ).clearDownloads(GONE)

        assertEquals(listOf(GONE), cleared)
    }

    private fun create(file: File): File = file.apply {
        parentFile.mkdirs()
        writeBytes(ByteArray(SIZE))
    }

    private suspend fun cached(fileId: String): List<File> {
        val thumbnail = create(File(harness.storagePaths.cacheDir, "thumbnails/$fileId.webp"))
        val preview = create(File(harness.storagePaths.cacheDir, "previews/$fileId.bin"))

        database.thumbnailDao().upsert(
            ThumbnailEntity(
                fileId = fileId,
                path = thumbnail.absolutePath,
                encrypted = false,
                width = SIZE,
                height = SIZE,
                sizeBytes = SIZE.toLong(),
                generatedAt = 1,
                lastAccessAt = 1
            )
        )
        database.cacheDao().upsert(
            CacheEntryEntity(
                path = preview.absolutePath,
                fileId = fileId,
                type = CacheEntryType.PREVIEW,
                sizeBytes = SIZE.toLong(),
                encrypted = false,
                createdAt = 1,
                lastAccessAt = 1
            )
        )

        return listOf(thumbnail, preview)
    }

    private suspend fun file(id: String, chatId: Long, local: File? = null) = files.upsert(
        FileEntity(
            id = id,
            folderId = null,
            name = id,
            sizeBytes = SIZE.toLong(),
            mimeType = "image/jpeg",
            category = FileCategory.IMAGE,
            localPath = local?.absolutePath,
            contentHash = null,
            chatId = chatId,
            messageId = null,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = BackupState.NONE,
            createdAt = 1,
            modifiedAt = 1,
            addedAt = 1
        )
    )

    private suspend fun transfer(id: String, chatId: Long, state: TransferState) =
        database.transferDao().upsert(
            TransferEntity(
                id = id,
                type = TransferType.UPLOAD,
                fileId = id,
                displayName = id,
                localPath = null,
                chatId = chatId,
                messageId = null,
                remoteFileId = null,
                sizeBytes = SIZE.toLong(),
                state = state,
                createdAt = 1,
                updatedAt = 1
            )
        )

    private companion object {
        const val GONE = 1L
        const val KEPT = 2L
        const val SIZE = 8
        const val LARGE_DRIVE = 501
        const val BAD_REQUEST = 400
    }
}
