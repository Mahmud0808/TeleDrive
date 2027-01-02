package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramLimits
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.repository.SyncHarness
import com.drdisagree.teledrive.data.repository.TEST_CHAT
import com.drdisagree.teledrive.data.repository.document
import com.drdisagree.teledrive.data.repository.manifest
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class UploadedCopyDrainTest {

    private val harness = SyncHarness()
    private val transfers = harness.database.transferDao()
    private val files = harness.database.fileDao()
    private val workDir: File = Files.createTempDirectory("uploaded-copy-drain").toFile()
    private val source = File(workDir, ID).apply { writeText(ID) }
    private var uploads = 0

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
    }

    @Test
    fun `retrying an uploaded file with no local copy finishes it`() = runBlocking {
        queue(TransferType.BACKUP, localPath = null, messageId = MESSAGE)

        drain()

        assertEquals(0, uploads)
        assertEquals(TransferState.COMPLETED, transfers.byId(ID)!!.state)
        assertEquals(BackupState.BACKED_UP, files.byId(ID)!!.backupState)
    }

    @Test
    fun `a file that was never uploaded still needs its local copy`() = runBlocking {
        queue(TransferType.BACKUP, localPath = null, messageId = null)

        drain()

        assertEquals(TransferState.FAILED, transfers.byId(ID)!!.state)
    }

    @Test
    fun `a backup already in the channel is not sent twice`() = runBlocking {
        queue(TransferType.BACKUP, source.absolutePath, MESSAGE)

        drain(channelHash = Hashing.sha256(source))

        assertEquals(0, uploads)
        assertEquals(TransferState.COMPLETED, transfers.byId(ID)!!.state)
        assertEquals(BackupState.BACKED_UP, files.byId(ID)!!.backupState)
    }

    @Test
    fun `a backup whose channel copy differs is sent`() = runBlocking {
        queue(TransferType.BACKUP, source.absolutePath, MESSAGE)

        drain(channelHash = "older")

        assertEquals(1, uploads)
        assertEquals(TransferState.COMPLETED, transfers.byId(ID)!!.state)
    }

    private suspend fun drain(channelHash: String? = null) {
        testDrainer(harness.database, telegram = telegram(channelHash))
            .drain(isStopped = { false }, onTerminalFailure = {})
    }

    private fun telegram(channelHash: String?): TelegramClient =
        object : TelegramClient by unused() {
            override suspend fun getLimits() = TelegramLimits.REGULAR

            override suspend fun getDocument(chatId: Long, messageId: Long): RemoteDocument {
                val sent = manifest(ID, ID, size = source.length()).copy(contentHash = channelHash)

                return document(messageId, harness.caption(sent))
            }

            override fun uploadDocument(
                chatId: Long,
                localPath: String,
                fileName: String,
                mimeType: String,
                caption: String,
                thumbnailPath: String?
            ): Flow<TelegramUploadEvent> = flow {
                uploads++
                emit(TelegramUploadEvent.Completed(document(MESSAGE + 1, caption)))
            }
        }

    private suspend fun queue(type: TransferType, localPath: String?, messageId: Long?) {
        files.upsert(
            FileEntity(
                id = ID,
                folderId = null,
                name = ID,
                sizeBytes = source.length(),
                mimeType = "application/octet-stream",
                category = FileCategory.OTHER,
                localPath = localPath,
                contentHash = null,
                chatId = TEST_CHAT,
                messageId = messageId,
                remoteFileId = null,
                remoteUniqueId = null,
                backupState = BackupState.UPLOADING,
                createdAt = 1,
                modifiedAt = 1,
                addedAt = 1
            )
        )

        transfers.upsert(
            TransferEntity(
                id = ID,
                type = type,
                fileId = ID,
                displayName = ID,
                localPath = null,
                chatId = TEST_CHAT,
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
        const val MESSAGE = 5L
    }
}
