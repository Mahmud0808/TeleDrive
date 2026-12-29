package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.telegram.TelegramClient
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class StoppedDrainTest {

    private val harness = SyncHarness()
    private val transfers = harness.database.transferDao()
    private val workDir: File = Files.createTempDirectory("stopped-drain").toFile()
    private val started = Channel<String>(Channel.UNLIMITED)

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
    }

    @Test
    fun `a stopped upload goes back in the queue and runs first next time`() = runBlocking {
        queue("first", createdAt = 1)
        queue("second", createdAt = 2)
        val drainer = testDrainer(harness.database, telegram = hangingTelegram())

        val stopped = drainInBackground(drainer)
        assertEquals("first", nextStarted())
        stopped.cancelAndJoin()

        assertEquals(TransferState.QUEUED, transfers.byId("first")!!.state)

        val resumed = drainInBackground(drainer)
        assertEquals("first", nextStarted())
        resumed.cancelAndJoin()
    }

    @Test
    fun `an upload paused just before the stop stays paused`() = runBlocking {
        queue("first", createdAt = 1)
        val drainer = testDrainer(harness.database, telegram = hangingTelegram())

        val stopped = drainInBackground(drainer)
        nextStarted()
        transfers.setState("first", TransferState.PAUSED, 2)
        stopped.cancelAndJoin()

        assertEquals(TransferState.PAUSED, transfers.byId("first")!!.state)
    }

    private fun CoroutineScope.drainInBackground(drainer: TransferQueueDrainer): Job =
        launch(Dispatchers.Default) {
            drainer.drain(isStopped = { false }, onTerminalFailure = {})
        }

    private suspend fun nextStarted(): String = withTimeout(20.seconds) { started.receive() }

    private fun hangingTelegram(): TelegramClient = object : TelegramClient by unused() {
        override suspend fun getLimits() = TelegramLimits.REGULAR

        override fun uploadDocument(
            chatId: Long,
            localPath: String,
            fileName: String,
            mimeType: String,
            caption: String,
            thumbnailPath: String?
        ): Flow<TelegramUploadEvent> = flow {
            started.send(fileName)
            awaitCancellation()
        }
    }

    private suspend fun queue(id: String, createdAt: Long) {
        val source = File(workDir, id).apply { writeText(id) }

        harness.database.fileDao().upsert(
            FileEntity(
                id = id,
                folderId = null,
                name = id,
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
                id = id,
                type = TransferType.UPLOAD,
                fileId = id,
                displayName = id,
                localPath = null,
                chatId = 1,
                messageId = null,
                remoteFileId = null,
                sizeBytes = source.length(),
                state = TransferState.QUEUED,
                createdAt = createdAt,
                updatedAt = 1
            )
        )
    }
}
