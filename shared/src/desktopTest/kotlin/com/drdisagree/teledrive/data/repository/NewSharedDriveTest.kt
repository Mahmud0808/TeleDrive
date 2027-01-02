package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import com.drdisagree.teledrive.core.telegram.DriveAccessChange
import com.drdisagree.teledrive.core.telegram.StorageChannel
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NewSharedDriveTest {

    private val harness = SyncHarness()
    private val channels = harness.database.storageChannelDao()
    private var changes: List<DriveAccessChange> = emptyList()
    private var onStart: () -> List<StorageChannel> = { emptyList() }
    private val reachable = mutableMapOf<Long, StorageChannel>()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `a drive shared while the app was closed is added at start`() = runBlocking {
        onStart = { listOf(shared(SHARED, DriveAccess.VIEW)) }

        assertEquals(listOf("Family"), announced())
        assertEquals(DriveAccess.VIEW, channels.byId(SHARED)?.access)
        assertEquals(DriveAccess.VIEW, harness.driveKeys.access.of(SHARED))
    }

    @Test
    fun `a drive shared while the app is open is added`() = runBlocking {
        reachable[SHARED] = shared(SHARED, DriveAccess.EDIT)
        changes = listOf(DriveAccessChange(SHARED, DriveAccess.EDIT))

        assertEquals(listOf("Family"), announced())
        assertEquals(DriveAccess.EDIT, harness.driveKeys.access.of(SHARED))
    }

    @Test
    fun `a drive is announced once`() = runBlocking {
        onStart = { listOf(shared(SHARED, DriveAccess.VIEW)) }
        reachable[SHARED] = shared(SHARED, DriveAccess.VIEW)
        changes = List(REPEATS) { DriveAccessChange(SHARED, DriveAccess.VIEW) }

        assertEquals(listOf("Family"), announced())
        assertEquals(emptyList<String>(), announced())
    }

    @Test
    fun `a drive already in the list is left alone`() = runBlocking {
        channels.upsert(
            StorageChannelEntity(chatId = SHARED, title = "TeleDrive Family", addedAt = 1, lastOpenedAt = 1)
        )
        onStart = { listOf(shared(SHARED, DriveAccess.VIEW)) }

        assertEquals(emptyList<String>(), announced())
        assertEquals(1L, channels.byId(SHARED)?.lastOpenedAt)
    }

    @Test
    fun `own channels, lost channels and other channels are ignored`() = runBlocking {
        reachable[OWN] = shared(OWN, DriveAccess.OWNER)
        reachable[LOST] = shared(LOST, DriveAccess.VIEW)
        changes = listOf(
            DriveAccessChange(OWN, DriveAccess.OWNER),
            DriveAccessChange(LOST, null),
            DriveAccessChange(NEWS, DriveAccess.VIEW)
        )

        assertEquals(emptyList<String>(), announced())
        assertNull(channels.byId(NEWS))
    }

    @Test
    fun `a failed look at start does not stop live additions`() = runBlocking {
        onStart = { throw TelegramException(RATE_LIMIT_CODE, "Too Many Requests: retry after 30") }
        reachable[SHARED] = shared(SHARED, DriveAccess.VIEW)
        changes = listOf(DriveAccessChange(SHARED, DriveAccess.VIEW))

        assertEquals(listOf("Family"), announced())
    }

    private fun shared(chatId: Long, access: DriveAccess) =
        StorageChannel(chatId = chatId, title = "TeleDrive Family", documentCount = 0, access = access)

    private suspend fun announced(): List<String> = repository().newSharedDrives().toList().map { it.displayName }

    private fun repository() = ChannelRepositoryImpl(
        channelDao = channels,
        telegramClient = object : TelegramClient by unused() {
            override fun driveAccessChanges(): Flow<DriveAccessChange> = changes.asFlow()
            override suspend fun sharedDrives(knownChatIds: Set<Long>) = onStart()
            override suspend fun sharedDrive(chatId: Long): StorageChannel? = reachable[chatId]
            override suspend fun fetchChannelPhoto(chatId: Long): String? = null
        },
        settingsRepository = harness.settings,
        syncRepository = unused<SyncRepository>(),
        channelOwnership = ChannelOwnership(
            harness.database.fileDao(),
            harness.database.folderDao(),
            harness.database.exclusionDao()
        ),
        exclusionRepository = object : ExclusionRepository by unused() {
            override suspend fun ensureDefaults(chatId: Long) = Unit
        },
        photoPreparer = unused<ChannelPhotoPreparer>(),
        storagePaths = unused<AppStoragePaths>(),
        driveKeys = harness.driveKeys,
        driveDataCleaner = harness.driveDataCleaner()
    )

    private companion object {
        const val OWN = 1L
        const val SHARED = 2L
        const val LOST = 3L
        const val NEWS = 4L
        const val REPEATS = 3
        const val RATE_LIMIT_CODE = 429
    }
}
