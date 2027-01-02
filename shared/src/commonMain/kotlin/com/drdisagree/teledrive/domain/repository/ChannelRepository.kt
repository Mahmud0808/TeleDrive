package com.drdisagree.teledrive.domain.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.DriveSort
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import kotlinx.coroutines.flow.Flow

interface ChannelRepository {

    fun observeChannels(): Flow<List<DriveChannel>>

    suspend fun refresh(namedFirst: Boolean = false): AppResult<List<DriveChannel>>

    suspend fun refreshKnown(): AppResult<Unit>

    /** True only when the active drive's channel is confirmed gone. */
    suspend fun activeDriveMissing(): Boolean

    fun lostDrives(): Flow<Long>

    fun newSharedDrives(): Flow<DriveChannel>

    suspend fun pruneDeleted(): AppResult<Int>

    suspend fun create(label: String): AppResult<DriveChannel>

    /** [index] false lets onboarding defer indexing to the pass it runs at the end of setup. */
    suspend fun switchTo(chatId: Long, index: Boolean = true): AppResult<Unit>

    suspend fun rename(chatId: Long, label: String): AppResult<Unit>

    suspend fun setPhoto(chatId: Long, imagePath: String?): AppResult<Unit>

    suspend fun setGeneratedPhoto(chatId: Long, pixels: IntArray, size: Int): AppResult<Unit>

    suspend fun deleteRemotely(chatId: Long): AppResult<Unit>

    suspend fun backupFolders(chatId: Long): Set<String>

    suspend fun setBackupFolders(chatId: Long, folders: Set<String>)

    suspend fun activeBackupFolders(chatId: Long): Set<String>

    suspend fun setBackupFolderPaused(chatId: Long, folder: String, paused: Boolean)

    suspend fun replacingBackupFolders(chatId: Long): Set<String>

    suspend fun setBackupFolderReplacing(chatId: Long, folder: String, replacing: Boolean)

    suspend fun setBackupPaused(chatId: Long, paused: Boolean)

    suspend fun setEncryptUploads(chatId: Long, encrypt: Boolean)

    /**
     * A drive that was never sorted on its own follows the sort shared by every drive. Sorting a
     * drive that is not registered yet changes the shared one.
     */
    fun observeActiveSort(): Flow<DriveSort>

    suspend fun setActiveFileSort(field: FileSortField, direction: SortDirection)

    suspend fun setActiveFolderSort(field: FileSortField, direction: SortDirection)
}
