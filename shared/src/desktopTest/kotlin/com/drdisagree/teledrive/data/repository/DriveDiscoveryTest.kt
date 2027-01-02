package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import com.drdisagree.teledrive.core.telegram.StorageChannel
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveDiscoveryTest {

    private val harness = SyncHarness()
    private val channels = harness.database.storageChannelDao()
    private var scans = 0
    private var onScan: (scan: Int) -> List<StorageChannel> = { emptyList() }

    @After
    fun tearDown() = harness.close()

    @Test
    fun `an account without drives is scanned once`() = runBlocking {
        val result = repository().refresh()

        assertEquals(AppResult.Success(emptyList<Any>()), result)
        assertEquals(1, scans)
    }

    @Test
    fun `a request left unanswered is reported instead of an empty list`() = runBlocking {
        onScan = { throw TelegramException(TelegramException.TIMEOUT_CODE, "Telegram did not answer LoadChats") }

        val error = (repository().refresh() as AppResult.Failure).error

        assertEquals(AppError.TelegramError(TelegramException.TIMEOUT_CODE, "Telegram did not respond"), error)
        assertEquals(1, scans)
    }

    @Test
    fun `a rate limit is reported with its wait`() = runBlocking {
        onScan = { throw TelegramException.from(RATE_LIMIT_CODE, "Too Many Requests: retry after $WAIT_SECONDS") }

        val error = (repository().refresh() as AppResult.Failure).error

        assertEquals(AppError.RateLimited(WAIT_SECONDS), error)
    }

    @Test
    fun `a failed scan keeps the known drives`() = runBlocking {
        channels.upsert(drive(1))
        onScan = { throw TelegramException(ABORTED_CODE, "Request aborted") }

        assertTrue(repository().refresh() is AppResult.Failure)
        assertNotNull(channels.byId(1))
    }

    @Test
    fun `a known drive missing from the first scan is looked for again`() = runBlocking {
        channels.upsert(drive(1))
        channels.upsert(drive(2))
        onScan = { scan -> if (scan == 1) listOf(found(1)) else listOf(found(1), found(2)) }

        val result = repository().refresh() as AppResult.Success

        assertEquals(setOf(1L, 2L), result.value.map { it.chatId }.toSet())
        assertEquals(2, scans)
    }

    private fun drive(chatId: Long) = StorageChannelEntity(
        chatId = chatId,
        title = "TeleDrive",
        addedAt = 1,
        lastOpenedAt = 1,
        defaultsSeeded = true
    )

    private fun found(chatId: Long) =
        StorageChannel(chatId = chatId, title = "TeleDrive", documentCount = 0)

    private fun repository() = ChannelRepositoryImpl(
        channelDao = channels,
        telegramClient = object : TelegramClient by unused() {
            override suspend fun listStorageChannels(
                knownChatIds: List<Long>,
                namedFirst: Boolean
            ): List<StorageChannel> = onScan(++scans)

            override suspend fun fetchChannelPhoto(chatId: Long): String? = null
        },
        settingsRepository = harness.settings,
        syncRepository = unused<SyncRepository>(),
        channelOwnership = ChannelOwnership(
            harness.database.fileDao(),
            harness.database.folderDao(),
            harness.database.exclusionDao()
        ),
        exclusionRepository = unused<ExclusionRepository>(),
        photoPreparer = unused<ChannelPhotoPreparer>(),
        storagePaths = unused<AppStoragePaths>(),
        driveKeys = harness.driveKeys,
        driveDataCleaner = harness.driveDataCleaner()
    )

    private companion object {
        const val RATE_LIMIT_CODE = 429
        const val ABORTED_CODE = 500
        const val WAIT_SECONDS = 30
    }
}
