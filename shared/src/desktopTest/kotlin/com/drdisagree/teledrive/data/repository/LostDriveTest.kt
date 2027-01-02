package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import com.drdisagree.teledrive.core.telegram.DriveAccessChange
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LostDriveTest {

    private val harness = SyncHarness()
    private val channels = harness.database.storageChannelDao()
    private var changes: Flow<DriveAccessChange> = emptyList<DriveAccessChange>().asFlow()
    private var exists: Boolean? = false
    private var onLeave: suspend () -> Unit = {}

    @After
    fun tearDown() = harness.close()

    @Test
    fun `losing access to a drive is reported`() = runBlocking {
        register(SHARED)

        assertEquals(listOf(SHARED), lost(DriveAccessChange(SHARED, null)))
    }

    @Test
    fun `a drive that can still be reached is kept`() = runBlocking {
        register(SHARED)

        exists = true
        assertEquals(emptyList<Long>(), lost(DriveAccessChange(SHARED, null)))

        exists = null
        assertEquals(emptyList<Long>(), lost(DriveAccessChange(SHARED, null)))
    }

    @Test
    fun `other channels are ignored`() = runBlocking {
        register(SHARED)

        assertEquals(emptyList<Long>(), lost(DriveAccessChange(OTHER, null)))
    }

    @Test
    fun `a changed role applies at once`() = runBlocking {
        register(SHARED)

        assertEquals(emptyList<Long>(), lost(DriveAccessChange(SHARED, DriveAccess.EDIT)))
        assertEquals(DriveAccess.EDIT, harness.driveKeys.access.of(SHARED))
        assertEquals(DriveAccess.EDIT, channels.byId(SHARED)?.access)

        lost(DriveAccessChange(SHARED, DriveAccess.VIEW))
        assertEquals(DriveAccess.VIEW, harness.driveKeys.access.of(SHARED))
    }

    @Test
    fun `leaving a drive yourself is not reported as lost`() = runBlocking {
        register(OWN)
        register(SHARED)
        harness.driveKeys.access.set(SHARED, DriveAccess.VIEW)

        val live = MutableSharedFlow<DriveAccessChange>()
        changes = live
        val repository = repository()
        val reported = mutableListOf<Long>()
        val following = launch { repository.lostDrives().collect { reported += it } }
        yield()

        onLeave = { live.emit(DriveAccessChange(SHARED, null)) }
        repository.deleteRemotely(SHARED)
        live.emit(DriveAccessChange(SHARED, null))
        yield()
        following.cancel()

        assertEquals(emptyList<Long>(), reported)
        assertNull(channels.byId(SHARED))
    }

    private suspend fun register(chatId: Long) = channels.upsert(
        StorageChannelEntity(chatId = chatId, title = "TeleDrive", addedAt = 1, lastOpenedAt = 1)
    )

    private suspend fun lost(change: DriveAccessChange): List<Long> {
        changes = listOf(change).asFlow()
        return repository().lostDrives().toList()
    }

    private fun repository() = ChannelRepositoryImpl(
        channelDao = channels,
        telegramClient = object : TelegramClient by unused() {
            override fun driveAccessChanges(): Flow<DriveAccessChange> = changes
            override suspend fun chatExists(chatId: Long): Boolean? = exists
            override suspend fun leaveStorageChannel(chatId: Long) = onLeave()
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
        const val OWN = 1L
        const val SHARED = 2L
        const val OTHER = 3L
    }
}
