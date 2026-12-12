package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramLimits
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.core.telegram.TransferTurns
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.repository.SyncHarness
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConcurrentTransfersTest {

    @Test
    fun `uploads remain serial even with six configured slots`() =
        exercise(6, TransferType.UPLOAD, expected = 1)

    @Test
    fun `six downloads share the same bound`() = exercise(6, TransferType.DOWNLOAD)

    @Test
    fun `one slot serializes downloads`() = exercise(1, TransferType.DOWNLOAD)

    @Test
    fun `an upload leaves five slots available for downloads`() =
        exercise(6, TransferType.DOWNLOAD, mixed = true)

    @Test
    fun `claiming a stale row cannot restart a cancelled file`() = runBlocking {
        SyncHarness().use { harness ->
            val dao = harness.database.transferDao()
            dao.upsert(
                TransferEntity(
                    "cancelled", TransferType.DOWNLOAD, "id", "fixture", null, 1, null, "remote",
                    sizeBytes = 16, state = TransferState.QUEUED, createdAt = 1, updatedAt = 1
                )
            )
            val row = dao.nextQueuedOf(listOf(TransferType.DOWNLOAD), 1).single()
            dao.setState(row.id, TransferState.CANCELLED, 2)
            assertEquals(0, dao.claimQueued(row.id, 3))
            assertEquals(TransferState.CANCELLED, dao.byId(row.id)!!.state)
        }
    }

    private fun exercise(
        limit: Int,
        type: TransferType,
        expected: Int = limit,
        mixed: Boolean = false
    ) = runBlocking {
        SyncHarness().use { harness ->
            val db = harness.database
            val dao = db.transferDao()
            val ids = List(expected + 2) { "file-$it" }
            val finish = ids.associateWith { CompletableDeferred<Unit>() }
            val active = AtomicInteger()
            val peak = AtomicInteger()

            // Hold each transport open until its progress has reached Room.
            suspend fun transfer(id: String, progress: suspend (Long) -> Unit) {
                peak.accumulateAndGet(active.incrementAndGet(), ::maxOf)
                try {
                    delay(1100)
                    progress(4)
                    finish.getValue(id).await()
                    progress(8)
                } finally {
                    active.decrementAndGet()
                }
            }
            val telegram = object : TelegramClient by unused() {
                override suspend fun getLimits() = TelegramLimits.REGULAR

                override fun uploadDocument(
                    chatId: Long, localPath: String, fileName: String, mimeType: String,
                    caption: String, thumbnailPath: String?
                ) = flow {
                    transfer(File(localPath).name) { emit(TelegramUploadEvent.Progress(it, 16)) }
                }

                override fun downloadDocument(remoteFileId: String) = flow {
                    transfer(remoteFileId) { emit(TelegramDownloadEvent.Progress(it, 16)) }
                }
            }
            ids.forEachIndexed { index, id ->
                val path = File(harness.storagePaths.filesDir, id).apply { writeBytes(ByteArray(16)) }
                db.fileDao().upsert(
                    FileEntity(
                        id, folderId = null, name = id, sizeBytes = 16, mimeType = "text/plain",
                        category = FileCategory.IMAGE, localPath = path.path, contentHash = null,
                        chatId = 1, messageId = null, remoteFileId = id, remoteUniqueId = null,
                        backupState = BackupState.QUEUED, createdAt = 1, modifiedAt = 1, addedAt = 1
                    )
                )
                dao.upsert(
                    TransferEntity(
                        id, if (mixed && (index == 0 || index == expected)) TransferType.UPLOAD else type,
                        fileId = id, displayName = id, localPath = path.path,
                        chatId = 1, messageId = null, remoteFileId = id, sizeBytes = 16,
                        state = TransferState.QUEUED, createdAt = index.toLong(), updatedAt = 1
                    )
                )
            }
            val prefs = UserPreferences(transferConcurrency = limit, encryptFiles = false)
            val drainer = db.testDrainer(prefs, telegram = telegram)
            withTimeout(25_000L) {
                val drain = async { drainer.drain({ false }, {}) }
                suspend fun progressing(count: Int) {
                    dao.observeActive(20, null).first { rows ->
                        rows.count { it.state == TransferState.RUNNING && it.transferredBytes > 0 } == count
                    }
                }
                progressing(expected)
                assertEquals(TransferState.QUEUED, dao.byId(ids[expected])!!.state)
                dao.setState(ids[0], TransferState.CANCELLED, System.currentTimeMillis())
                finish.getValue(ids[0]).complete(Unit)
                dao.observeActive(20, null).first { rows ->
                    rows.any { it.id == ids[expected] && it.transferredBytes > 0 }
                }
                // Ending without Completed makes the real executor report a terminal failure.
                finish.getValue(ids[1]).complete(Unit)
                dao.observeActive(20, null).first { rows ->
                    rows.any { it.id == ids.last() && it.transferredBytes > 0 }
                }
                assertEquals(TransferState.FAILED, dao.byId(ids[1])!!.state)
                finish.values.forEach { it.complete(Unit) }
                assertEquals(TransferDrainResult.COMPLETED, drain.await())
            }
            assertEquals(TransferState.CANCELLED, dao.byId(ids[0])!!.state)
            assertEquals(expected, peak.get())
            assertEquals(0, active.get())
        }
    }

    @Test
    fun `priority rotates between competing requests and releases on cancellation`() = runBlocking {
        val turns = TransferTurns(intervalMs = 10)
        val boosted = mutableSetOf<Int>()
        val seen = mutableSetOf<Int>()
        val jobs = List(6) { id ->
            launch {
                turns.participate { high ->
                    if (high) {
                        assertTrue(boosted.isEmpty())
                        boosted.add(id)
                        seen.add(id)
                    } else {
                        boosted.remove(id)
                    }
                }
            }
        }
        withTimeout(2000L) { while (seen.size < 6) delay(5) }
        jobs.forEach { it.cancelAndJoin() }
        assertTrue(boosted.isEmpty())
    }
}
