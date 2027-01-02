package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramLimits
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.repository.SyncHarness
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RateLimitedDrainTest {

    private val harness = SyncHarness()
    private val transfers = harness.database.transferDao()
    private val files = harness.database.fileDao()
    private val workDir: File = Files.createTempDirectory("rate-limited-drain").toFile()
    private val waits = RateLimitWaits()
    private var attempts = 0

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
    }

    @Test
    fun `a rate limited upload finishes even with no retries allowed`() = runBlocking {
        queue()

        drain { attempt -> if (attempt < SENT_ON) throw rateLimit(seconds = 0) }

        assertEquals(SENT_ON, attempts)
        assertTrue(waits.resumeTimes.value.isEmpty())
        assertEquals(TransferState.COMPLETED, transfers.byId(ID)!!.state)
        assertEquals(BackupState.BACKED_UP, files.byId(ID)!!.backupState)
    }

    @Test
    fun `any other error still uses up the retries`() = runBlocking {
        queue()

        drain { throw TelegramException.from(SERVER_ERROR, "Internal") }

        assertEquals(1, attempts)
        assertEquals(TransferState.FAILED, transfers.byId(ID)!!.state)
        assertEquals(BackupState.FAILED, files.byId(ID)!!.backupState)
    }

    @Test
    fun `cancelling ends a long rate limit wait at once`() = runBlocking {
        queue()
        val partsDir = File(workDir, "parts").apply { mkdirs() }
        val scratch = File(partsDir, "$ID.0.part").apply { writeText("cached part") }
        val sidecar = File(partsDir, "$ID.0.part.sha256").apply { writeText("0:11:abc") }

        val draining = launch(Dispatchers.Default) {
            drain { throw rateLimit(seconds = LONG_WAIT) }
        }

        withTimeout(20.seconds) {
            val resumesAt = waits.resumeTimes.first { ID in it }.getValue(ID)
            assertTrue(-resumesAt.elapsedNow() in (LONG_WAIT / 2).seconds..(LONG_WAIT + 1).seconds)

            files.observeById(ID).first { attempts == 1 && it?.backupState == BackupState.QUEUED }
            assertEquals(TransferState.RUNNING, transfers.byId(ID)!!.state)

            transfers.setState(ID, TransferState.CANCELLED, 2)
            draining.join()
        }

        assertEquals(1, attempts)
        assertTrue(waits.resumeTimes.value.isEmpty())
        assertEquals(TransferState.CANCELLED, transfers.byId(ID)!!.state)
        assertFalse("scratch part should be deleted when cancelled during wait", scratch.exists())
        assertFalse("scratch sidecar should be deleted when cancelled during wait", sidecar.exists())
    }

    @Test
    fun `repeated rate limits use the delay Telegram gives`() = runBlocking {
        queue()
        val observedWaits = mutableListOf<Boolean>()
        val collector = launch(Dispatchers.Default) {
            waits.resumeTimes.collect { map ->
                val mark = map[ID] ?: return@collect
                observedWaits += (-mark.elapsedNow() <= 2.seconds)
            }
        }

        drain { attempt -> if (attempt < SENT_ON) throw rateLimit(seconds = 1) }
        collector.cancel()

        assertEquals(SENT_ON, attempts)
        assertTrue("expected all repeated waits to stay within retryAfter + 1s", observedWaits.isNotEmpty())
        assertTrue("expected no backoff escalation beyond retryAfter + 1s", observedWaits.all { it })
        assertEquals(TransferState.COMPLETED, transfers.byId(ID)!!.state)
    }

    private suspend fun drain(onUpload: (attempt: Int) -> Unit) {
        val paths = object : AppStoragePaths by unused() {
            override val cacheDir: File = workDir
        }
        val dispatchers = object : DispatcherProvider {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
        }
        testDrainer(
            harness.database,
            telegram = telegram(onUpload),
            waits = waits,
            storagePaths = paths,
            dispatchers = dispatchers
        ).drain(isStopped = { false }, onTerminalFailure = {})
    }

    private fun rateLimit(seconds: Int) =
        TelegramException.from(FILE_ERROR, "Too Many Requests: retry after $seconds")

    private fun telegram(onUpload: (Int) -> Unit): TelegramClient =
        object : TelegramClient by unused() {
            override suspend fun getLimits() = TelegramLimits.REGULAR

            override fun uploadDocument(
                chatId: Long,
                localPath: String,
                fileName: String,
                mimeType: String,
                caption: String,
                thumbnailPath: String?
            ): Flow<TelegramUploadEvent> = flow {
                onUpload(++attempts)
                emit(TelegramUploadEvent.Completed(sent(chatId, fileName, mimeType, caption)))
            }
        }

    private fun sent(chatId: Long, fileName: String, mimeType: String, caption: String) =
        RemoteDocument(
            chatId = chatId,
            messageId = 1,
            remoteFileId = "remote",
            uniqueFileId = "unique",
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = 1,
            caption = caption,
            dateSeconds = 1
        )

    private suspend fun queue() {
        val source = File(workDir, ID).apply { writeText(ID) }

        files.upsert(
            FileEntity(
                id = ID,
                folderId = null,
                name = ID,
                sizeBytes = source.length(),
                mimeType = "application/octet-stream",
                category = FileCategory.OTHER,
                localPath = source.absolutePath,
                contentHash = null,
                chatId = 1,
                messageId = null,
                remoteFileId = null,
                remoteUniqueId = null,
                backupState = BackupState.QUEUED,
                createdAt = 1,
                modifiedAt = 1,
                addedAt = 1
            )
        )

        transfers.upsert(
            TransferEntity(
                id = ID,
                type = TransferType.UPLOAD,
                fileId = ID,
                displayName = ID,
                localPath = null,
                chatId = 1,
                messageId = null,
                remoteFileId = null,
                sizeBytes = source.length(),
                state = TransferState.QUEUED,
                createdAt = 1,
                updatedAt = 1
            )
        )
    }

    private companion object {
        const val ID = "first"
        const val SENT_ON = 3
        const val FILE_ERROR = 400
        const val SERVER_ERROR = 500
        const val LONG_WAIT = 600
    }
}
