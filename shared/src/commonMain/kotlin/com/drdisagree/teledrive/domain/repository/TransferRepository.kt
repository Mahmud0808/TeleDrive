package com.drdisagree.teledrive.domain.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.PendingUploads
import com.drdisagree.teledrive.domain.model.TransferProgress
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.domain.model.TransferSection
import kotlinx.coroutines.flow.Flow

interface TransferRepository {

    /** Bounded, because a backup can queue tens of thousands of transfers. */
    fun observeSection(
        section: TransferSection,
        limit: Int,
        chatId: Long? = null
    ): Flow<List<TransferTask>>

    fun observeSectionCount(section: TransferSection, chatId: Long? = null): Flow<Int>

    fun observeActiveCount(chatId: Long? = null): Flow<Int>

    fun observeActiveProgress(chatId: Long? = null): Flow<TransferProgress>

    fun observeActiveForFile(fileId: String): Flow<TransferTask?>

    fun observeActiveDownloads(): Flow<List<TransferTask>>

    suspend fun enqueueUpload(fileId: String, priority: Int = 0): AppResult<String>

    suspend fun enqueuePendingUploads(): AppResult<PendingUploads>

    suspend fun unavailablePendingCount(chatId: Long?): Int

    suspend fun removeMissingFiles(chatId: Long?): Int

    /**
     * Checks are answered once per run and rows written in batches, so a large scan avoids a round
     * trip per file.
     */
    suspend fun enqueueBackupBatch(fileIds: List<String>, sessionId: String): AppResult<Int>

    suspend fun enqueueDownload(fileId: String, priority: Int = 0): AppResult<String>

    /** Downloads again; the copy an earlier download saved only goes once the new one is verified. */
    suspend fun enqueueReplacement(fileId: String): AppResult<String>

    suspend fun pause(id: String)

    suspend fun resume(id: String)

    suspend fun cancel(id: String)

    suspend fun cancelForFiles(fileIds: List<String>)

    suspend fun retry(id: String)

    suspend fun retryFailed(chatId: Long? = null)

    suspend fun pauseAll(chatId: Long? = null)

    suspend fun resumeAll(chatId: Long? = null)

    suspend fun cancelAll(chatId: Long? = null)

    suspend fun clearFinished(chatId: Long? = null)

    suspend fun recoverOrphanedTransfers()

    suspend fun discardLeftoverParts()

    suspend fun requeueRunningBackups()

    suspend fun cancelWaitingBackups(chatId: Long, matches: (path: String, sizeBytes: Long) -> Boolean)
}
