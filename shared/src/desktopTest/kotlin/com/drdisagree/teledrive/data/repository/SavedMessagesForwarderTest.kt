package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.telegram.ForwardBatchResult
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.ForwardSavedPlan
import com.drdisagree.teledrive.domain.model.ForwardSavedResult
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedMessagesForwarderTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val files = database.fileDao()
    private val folders = database.folderDao()
    private val telegram = harness.telegram
    private val forwarder = SavedMessagesForwarder(files, telegram)

    @After
    fun tearDown() = harness.close()

    @Test
    fun `forwards ids in ascending order per source chat`() = runBlocking {
        files.upsert(testFile("c", messageId = MSG_THREE))
        files.upsert(testFile("a", messageId = MSG_ONE))
        files.upsert(testFile("b", messageId = MSG_TWO))

        val result = forwarder.forward(listOf("c", "a", "b", "a"))

        assertEquals(AppResult.Success(ForwardSavedResult(forwarded = 3)), result)
        assertEquals(listOf(TEST_CHAT to listOf(MSG_ONE, MSG_TWO, MSG_THREE)), telegram.forwardedBatches)
    }

    @Test
    fun `splits large selections into batches of at most 100`() = runBlocking {
        val ids = (1..BATCH_TOTAL).map { index ->
            val id = "f$index"
            files.upsert(testFile(id, messageId = (BATCH_TOTAL + 1 - index).toLong()))
            id
        }

        val result = forwarder.forward(ids)

        assertEquals(AppResult.Success(ForwardSavedResult(forwarded = BATCH_TOTAL)), result)
        assertEquals(
            listOf(MAX_BATCH, MAX_BATCH, REMAINDER),
            telegram.forwardedBatches.map { it.second.size }
        )
        assertEquals(
            (1L..BATCH_TOTAL.toLong()).toList(),
            telegram.forwardedBatches.flatMap { it.second }
        )
    }

    @Test
    fun `counts split files accurately across confirmed failed unconfirmed and missing`() =
        runBlocking {
            val partDao = database.filePartDao()
            files.upsert(testFile("split-ok", messageId = MSG_ONE, partCount = 2))
            partDao.upsert(testPart("split-ok", index = 0, messageId = MSG_ONE))
            partDao.upsert(testPart("split-ok", index = 1, messageId = MSG_ONE + 1))

            files.upsert(testFile("split-fail", messageId = MSG_TWO, partCount = 2))
            partDao.upsert(testPart("split-fail", index = 0, messageId = MSG_TWO))
            partDao.upsert(testPart("split-fail", index = 1, messageId = MSG_TWO + 1))

            files.upsert(testFile("split-pending", messageId = MSG_FOUR, partCount = 2))
            partDao.upsert(testPart("split-pending", index = 0, messageId = MSG_FOUR))
            partDao.upsert(testPart("split-pending", index = 1, messageId = MSG_FOUR + 1))

            files.upsert(testFile("split-missing", messageId = MSG_THREE, partCount = 2))
            partDao.upsert(testPart("split-missing", index = 0, messageId = MSG_THREE))

            telegram.onForward = { _, _ ->
                ForwardBatchResult(
                    confirmed = setOf(MSG_ONE, MSG_ONE + 1, MSG_TWO, MSG_FOUR),
                    failed = setOf(MSG_TWO + 1),
                    unconfirmed = setOf(MSG_FOUR + 1)
                )
            }

            val result = forwarder.forward(
                listOf("split-ok", "split-fail", "split-pending", "split-missing")
            )

            assertEquals(
                AppResult.Success(
                    ForwardSavedResult(
                        forwarded = 1,
                        skippedNotUploaded = 1,
                        failed = 1,
                        unconfirmed = 1
                    )
                ),
                result
            )
        }

    @Test
    fun `plan and forward share skip rules for encrypted unuploaded and trashed files`() =
        runBlocking {
            files.upsert(testFile("ok", messageId = MSG_ONE))
            files.upsert(testFile("enc-up", messageId = MSG_TWO, encrypted = true))
            files.upsert(testFile("enc-local", messageId = null, encrypted = true))
            files.upsert(testFile("local", messageId = null))
            files.upsert(testFile("trashed", messageId = MSG_THREE, trashedAt = TEST_TIMESTAMP))
            val ids = listOf("ok", "enc-up", "enc-local", "local", "trashed")

            val plan = forwarder.plan(ids)
            assertEquals(
                ForwardSavedPlan(
                    fileIds = ids,
                    eligible = 1,
                    skippedEncrypted = 1,
                    skippedNotUploaded = 2
                ),
                plan
            )

            val result = forwarder.forward(ids)
            assertEquals(
                AppResult.Success(
                    ForwardSavedResult(
                        forwarded = 1,
                        skippedEncrypted = 1,
                        skippedNotUploaded = 2
                    )
                ),
                result
            )
            assertEquals(listOf(TEST_CHAT to listOf(MSG_ONE)), telegram.forwardedBatches)
        }

    @Test
    fun `keeps prior batch success on partial failure`() = runBlocking {
        val ids = (1..PARTIAL_TOTAL).map { index ->
            val id = "p$index"
            files.upsert(testFile(id, messageId = index.toLong()))
            id
        }

        var call = 0
        telegram.onForward = { _, batch ->
            call++
            if (call == 2) throw TelegramException(BAD_REQUEST, "CHAT_FORWARDS_RESTRICTED")
            ForwardBatchResult(confirmed = batch.toSet())
        }

        val result = forwarder.forward(ids)

        assertEquals(
            AppResult.Success(
                ForwardSavedResult(
                    forwarded = MAX_BATCH,
                    failed = PARTIAL_TOTAL - MAX_BATCH,
                    error = AppError.TelegramError(BAD_REQUEST, "CHAT_FORWARDS_RESTRICTED")
                )
            ),
            result
        )
    }

    @Test
    fun `forwards each source chat separately and continues after chat restriction`() = runBlocking {
        files.upsert(testFile("c1", chatId = CHAT_ONE, messageId = MSG_ONE))
        files.upsert(testFile("c2", chatId = CHAT_TWO, messageId = MSG_TWO))

        telegram.onForward = { chatId, batch ->
            if (chatId == CHAT_ONE) {
                throw TelegramException(BAD_REQUEST, "CHAT_FORWARDS_RESTRICTED")
            }
            ForwardBatchResult(confirmed = batch.toSet())
        }

        val result = forwarder.forward(listOf("c1", "c2"))

        assertEquals(
            AppResult.Success(
                ForwardSavedResult(
                    forwarded = 1,
                    failed = 1,
                    error = AppError.TelegramError(BAD_REQUEST, "CHAT_FORWARDS_RESTRICTED")
                )
            ),
            result
        )
        assertEquals(
            listOf(CHAT_ONE to listOf(MSG_ONE), CHAT_TWO to listOf(MSG_TWO)),
            telegram.forwardedBatches
        )
    }

    @Test
    fun `stops remaining batches and chats after 429 from update error`() = runBlocking {
        files.upsert(testFile("c1", chatId = CHAT_ONE, messageId = MSG_ONE))
        files.upsert(testFile("c2", chatId = CHAT_TWO, messageId = MSG_TWO))
        val rateLimit = AppError.RateLimited(RETRY_SECONDS)

        telegram.onForward = { _, batch ->
            ForwardBatchResult(failed = batch.toSet(), error = rateLimit)
        }

        val result = forwarder.forward(listOf("c1", "c2"))

        assertEquals(
            AppResult.Success(ForwardSavedResult(forwarded = 0, failed = 2, error = rateLimit)),
            result
        )
        assertEquals(1, telegram.forwardedBatches.size)
    }

    @Test
    fun `counts timed out request as unconfirmed and stops remaining batches`() = runBlocking {
        val ids = (1..PARTIAL_TOTAL).map { index ->
            val id = "t$index"
            files.upsert(testFile(id, messageId = index.toLong()))
            id
        }
        telegram.onForward = { _, _ -> throw TelegramException(TelegramException.TIMEOUT_CODE, "timeout") }

        val result = forwarder.forward(ids)

        assertEquals(
            AppResult.Success(
                ForwardSavedResult(
                    forwarded = 0,
                    failed = PARTIAL_TOTAL - MAX_BATCH,
                    unconfirmed = MAX_BATCH,
                    error = AppError.Timeout()
                )
            ),
            result
        )
        assertEquals(1, telegram.forwardedBatches.size)
    }

    @Test
    fun `forwards nested folder tree through FileRepository excluding trashed files`() =
        runBlocking {
            folders.upsert(testFolder("root", parentId = null))
            folders.upsert(testFolder("child", parentId = "root"))
            files.upsert(testFile("f-root", folderId = "root", messageId = MSG_ONE))
            files.upsert(testFile("f-child", folderId = "child", messageId = MSG_TWO))
            files.upsert(
                testFile("f-trashed", folderId = "child", messageId = MSG_THREE, trashedAt = TEST_TIMESTAMP)
            )

            val repository = FileRepositoryImpl(
                fileDao = files,
                folderDao = folders,
                publishScheduler = unused(),
                localCopyDeleter = unused(),
                telegramClient = telegram,
                manifestCodec = harness.codec,
                folderPathResolver = harness.folderPaths,
                activeChannel = harness.activeChannel,
                noteStore = harness.noteStore,
                streamCrypto = StreamCrypto(),
                driveKeys = harness.driveKeys,
                settingsRepository = harness.settings,
                fileImporter = unused(),
                mediaMetadataExtractor = unused(),
                downloadWriter = unused()
            )

            val treeIds = repository.fileIdsInTree("root")
            val result = repository.forwardToSavedMessages(treeIds)

            assertEquals(AppResult.Success(ForwardSavedResult(forwarded = 2)), result)
            assertEquals(listOf(TEST_CHAT to listOf(MSG_ONE, MSG_TWO)), telegram.forwardedBatches)
        }

    private companion object {
        const val MAX_BATCH = 100
        const val REMAINDER = 5
        const val BATCH_TOTAL = 205
        const val PARTIAL_TOTAL = 120
        const val MSG_ONE = 10L
        const val MSG_TWO = 20L
        const val MSG_THREE = 30L
        const val MSG_FOUR = 40L
        const val CHAT_ONE = 101L
        const val CHAT_TWO = 202L
        const val BAD_REQUEST = 400
        const val RETRY_SECONDS = 12
    }
}

private const val TEST_FILE_SIZE = 100L
private const val TEST_PART_SIZE = 50L
private const val TEST_TIMESTAMP = 1_000L

private fun testFile(
    id: String,
    chatId: Long? = TEST_CHAT,
    messageId: Long?,
    folderId: String? = null,
    encrypted: Boolean = false,
    partCount: Int = 0,
    trashedAt: Long? = null
) = FileEntity(
    id = id,
    folderId = folderId,
    name = "$id.bin",
    sizeBytes = TEST_FILE_SIZE,
    mimeType = "application/octet-stream",
    category = FileCategory.OTHER,
    localPath = null,
    contentHash = null,
    chatId = if (messageId != null) chatId else null,
    messageId = messageId,
    remoteFileId = messageId?.let { "remote-$it" },
    remoteUniqueId = messageId?.let { "unique-$it" },
    backupState = if (messageId != null) BackupState.BACKED_UP else BackupState.NONE,
    isEncrypted = encrypted,
    partCount = partCount,
    trashedAt = trashedAt,
    createdAt = TEST_TIMESTAMP,
    modifiedAt = TEST_TIMESTAMP,
    addedAt = TEST_TIMESTAMP
)

private fun testPart(fileId: String, index: Int, messageId: Long) = FilePartEntity(
    fileId = fileId,
    partIndex = index,
    chatId = TEST_CHAT,
    messageId = messageId,
    remoteFileId = "remote-$messageId",
    remoteUniqueId = "unique-$messageId",
    plainOffset = index * TEST_PART_SIZE,
    plainSize = TEST_PART_SIZE,
    storedSize = TEST_PART_SIZE,
    uploadedAt = TEST_TIMESTAMP
)

private fun testFolder(id: String, parentId: String?) = FolderEntity(
    id = id,
    chatId = TEST_CHAT,
    parentId = parentId,
    name = id,
    createdAt = TEST_TIMESTAMP,
    modifiedAt = TEST_TIMESTAMP,
    changedAt = TEST_TIMESTAMP
)
