package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.domain.model.DriveSort
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DriveSortTest {

    private val harness = SyncHarness()
    private val channels = harness.database.storageChannelDao()
    private val repository = ChannelRepositoryImpl(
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

    @Before
    fun setUp() = runBlocking {
        channels.upsert(drive(PHOTOS))
        channels.upsert(drive(WORK))
        harness.settings.update {
            it.copy(
                storageChatId = PHOTOS,
                sortField = FileSortField.SIZE,
                sortDirection = SortDirection.DESCENDING,
                folderSortField = FileSortField.SIZE,
                folderSortDirection = SortDirection.DESCENDING
            )
        }
    }

    @After
    fun tearDown() = harness.close()

    @Test
    fun `a drive without its own sort uses the shared one`() = runBlocking {
        assertEquals(SHARED, sort())
    }

    @Test
    fun `sorting one drive leaves the other alone`() = runBlocking {
        repository.setActiveFileSort(FileSortField.NAME, SortDirection.ASCENDING)
        open(WORK)
        assertEquals(SHARED, sort())

        repository.setActiveFileSort(FileSortField.DATE_ADDED, SortDirection.DESCENDING)
        open(PHOTOS)
        assertEquals(
            SHARED.copy(fileField = FileSortField.NAME, fileDirection = SortDirection.ASCENDING),
            sort()
        )
    }

    @Test
    fun `files and folders are sorted separately`() = runBlocking {
        repository.setActiveFolderSort(FileSortField.NAME, SortDirection.ASCENDING)
        assertEquals(
            SHARED.copy(folderField = FileSortField.NAME, folderDirection = SortDirection.ASCENDING),
            sort()
        )

        repository.setActiveFileSort(FileSortField.DATE_MODIFIED, SortDirection.DESCENDING)
        assertEquals(
            DriveSort(
                fileField = FileSortField.DATE_MODIFIED,
                fileDirection = SortDirection.DESCENDING,
                folderField = FileSortField.NAME,
                folderDirection = SortDirection.ASCENDING
            ),
            sort()
        )
    }

    @Test
    fun `files and folders stay separate on a drive not registered yet`() = runBlocking {
        channels.delete(PHOTOS)

        repository.setActiveFileSort(FileSortField.NAME, SortDirection.ASCENDING)
        assertEquals(
            SHARED.copy(fileField = FileSortField.NAME, fileDirection = SortDirection.ASCENDING),
            sort()
        )

        repository.setActiveFolderSort(FileSortField.DATE_ADDED, SortDirection.DESCENDING)
        assertEquals(
            DriveSort(
                fileField = FileSortField.NAME,
                fileDirection = SortDirection.ASCENDING,
                folderField = FileSortField.DATE_ADDED,
                folderDirection = SortDirection.DESCENDING
            ),
            sort()
        )
    }

    private suspend fun sort(): DriveSort = repository.observeActiveSort().first()

    private suspend fun open(chatId: Long) = harness.settings.update { it.copy(storageChatId = chatId) }

    private fun drive(chatId: Long) =
        StorageChannelEntity(chatId = chatId, title = "TeleDrive", addedAt = 1, lastOpenedAt = 1)

    private companion object {
        const val PHOTOS = 7L
        const val WORK = 8L
        val SHARED = DriveSort(
            fileField = FileSortField.SIZE,
            fileDirection = SortDirection.DESCENDING,
            folderField = FileSortField.SIZE,
            folderDirection = SortDirection.DESCENDING
        )
    }
}
