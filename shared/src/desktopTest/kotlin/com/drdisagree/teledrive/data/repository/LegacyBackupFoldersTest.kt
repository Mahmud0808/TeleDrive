package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class LegacyBackupFoldersTest {

    private val harness = SyncHarness()
    private val channels = harness.database.storageChannelDao()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `device folders are adopted by one drive and do not come back`() = runBlocking {
        harness.settings.update { it.copy(backupFolders = setOf("/photos")) }
        channels.upsert(StorageChannelEntity(chatId = 1, title = "A", addedAt = 1, lastOpenedAt = 1))
        channels.upsert(StorageChannelEntity(chatId = 2, title = "B", addedAt = 1, lastOpenedAt = 0))
        val repository = repository()

        assertEquals(setOf("/photos"), repository.backupFolders(1))
        repository.setBackupFolders(1, emptySet())

        assertEquals(emptySet<String>(), repository.backupFolders(1))
        assertEquals(emptySet<String>(), repository.backupFolders(2))
    }

    private fun repository() = ChannelRepositoryImpl(
        channelDao = channels,
        telegramClient = unused<TelegramClient>(),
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
}
