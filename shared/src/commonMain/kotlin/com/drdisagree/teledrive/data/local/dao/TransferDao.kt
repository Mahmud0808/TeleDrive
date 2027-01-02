package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferStage
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transfer: TransferEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(transfers: List<TransferEntity>)

    @Query(
        """SELECT fileId FROM transfers
           WHERE fileId IN (:fileIds) AND state IN ('QUEUED', 'RUNNING', 'PAUSED')"""
    )
    suspend fun unfinishedFileIds(fileIds: List<String>): List<String>

    @Query(
        """SELECT EXISTS(SELECT 1 FROM transfers WHERE fileId = :fileId AND type = 'UPLOAD'
           AND state IN ('QUEUED', 'RUNNING', 'PAUSED', 'FAILED'))"""
    )
    suspend fun hasPendingUpload(fileId: String): Boolean

    @Query(
        """UPDATE transfers SET backupSessionId = :sessionId
           WHERE fileId IN (:fileIds) AND state IN ('QUEUED', 'RUNNING')"""
    )
    suspend fun adoptIntoSession(fileIds: List<String>, sessionId: String)

    @Update
    suspend fun update(transfer: TransferEntity)

    @Query("SELECT * FROM transfers WHERE id = :id")
    suspend fun byId(id: String): TransferEntity?

    @Query("SELECT * FROM transfers WHERE id = :id")
    fun observeById(id: String): Flow<TransferEntity?>

    @Query(
        """SELECT * FROM transfers WHERE state IN ('QUEUED', 'RUNNING')
           AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)
           ORDER BY priority DESC, createdAt ASC LIMIT :limit"""
    )
    fun observeActive(limit: Int, chatId: Long?): Flow<List<TransferEntity>>

    @Query(
        """SELECT * FROM transfers WHERE state = 'PAUSED'
           AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)
           ORDER BY createdAt ASC LIMIT :limit"""
    )
    fun observePaused(limit: Int, chatId: Long?): Flow<List<TransferEntity>>

    @Query(
        """SELECT * FROM transfers WHERE state = 'FAILED'
           AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)
           ORDER BY updatedAt DESC LIMIT :limit"""
    )
    fun observeFailed(limit: Int, chatId: Long?): Flow<List<TransferEntity>>

    @Query(
        """SELECT * FROM transfers WHERE state = 'COMPLETED'
           AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)
           ORDER BY COALESCE(completedAt, updatedAt) DESC LIMIT :limit"""
    )
    fun observeCompleted(limit: Int, chatId: Long?): Flow<List<TransferEntity>>

    @Query(
        """SELECT COUNT(*) FROM transfers
           WHERE state = :state AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)"""
    )
    fun observeCountByState(state: TransferState, chatId: Long?): Flow<Int>

    @Query(
        """SELECT * FROM transfers
           WHERE fileId = :fileId AND state IN ('QUEUED', 'RUNNING')
           ORDER BY createdAt ASC LIMIT 1"""
    )
    fun observeActiveForFile(fileId: String): Flow<TransferEntity?>

    @Query(
        """SELECT id FROM transfers
            WHERE fileId IN (:fileIds) AND state IN ('QUEUED', 'RUNNING', 'PAUSED')"""
    )
    suspend fun unfinishedIdsForFiles(fileIds: List<String>): List<String>

    @Query("SELECT * FROM transfers WHERE state = 'QUEUED' ORDER BY priority DESC, createdAt ASC LIMIT :limit")
    suspend fun nextQueued(limit: Int): List<TransferEntity>

    @Query(
        """SELECT * FROM transfers WHERE state = 'QUEUED' AND type != :type
           ORDER BY priority DESC, createdAt ASC LIMIT :limit"""
    )
    suspend fun nextQueuedExcept(type: TransferType, limit: Int): List<TransferEntity>

    @Query(
        """SELECT * FROM transfers WHERE state = 'QUEUED' AND type IN (:types)
           ORDER BY priority DESC, createdAt ASC LIMIT :limit"""
    )
    suspend fun nextQueuedOf(types: List<TransferType>, limit: Int): List<TransferEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM transfers WHERE state = 'QUEUED' AND type = :type)")
    suspend fun hasQueued(type: TransferType): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transfers WHERE state = 'RUNNING')")
    suspend fun hasRunning(): Boolean

    @Query(
        """SELECT COUNT(*) FROM transfers
           WHERE state IN ('QUEUED', 'RUNNING') AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)"""
    )
    fun observeActiveCount(chatId: Long?): Flow<Int>

    @Query(
        """SELECT * FROM transfers
           WHERE type IN ('DOWNLOAD', 'REPLACE') AND fileId IS NOT NULL AND state IN ('QUEUED', 'RUNNING')"""
    )
    fun observeActiveDownloads(): Flow<List<TransferEntity>>

    @Query(
        """SELECT EXISTS(SELECT 1 FROM transfers
           WHERE type IN ('DOWNLOAD', 'RESTORE', 'REPLACE') AND state IN ('QUEUED', 'RUNNING', 'PAUSED')
           AND (fileId IN (SELECT id FROM files WHERE remoteFileId = :remoteFileId)
           OR fileId IN (SELECT fileId FROM file_parts WHERE remoteFileId = :remoteFileId)))"""
    )
    suspend fun hasUnfinishedDownload(remoteFileId: String): Boolean

    @Query(
        """SELECT EXISTS(SELECT 1 FROM transfers
           WHERE type IN ('DOWNLOAD', 'RESTORE', 'REPLACE')
           AND (state = 'RUNNING' OR (state IN ('QUEUED', 'PAUSED') AND transferredBytes > 0)))"""
    )
    suspend fun hasStartedDownload(): Boolean

    @Query("UPDATE transfers SET localPath = :localPath WHERE id = :id")
    suspend fun setLocalPath(id: String, localPath: String?)

    @Query("UPDATE transfers SET stage = :stage, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setStage(id: String, stage: TransferStage?, updatedAt: Long)

    @Query(
        """UPDATE transfers SET transferredBytes = :transferred, speedBytesPerSecond = :speed,
           updatedAt = :updatedAt WHERE id = :id"""
    )
    suspend fun updateProgress(id: String, transferred: Long, speed: Long, updatedAt: Long)

    @Query("UPDATE transfers SET state = 'RUNNING', updatedAt = :now WHERE id = :id AND state = 'QUEUED'")
    suspend fun claimQueued(id: String, now: Long): Int

    @Query("UPDATE transfers SET state = :state, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setState(id: String, state: TransferState, updatedAt: Long)

    @Query(
        """UPDATE transfers SET state = :state, errorMessage = :error, updatedAt = :updatedAt
           WHERE id = :id"""
    )
    suspend fun setFailed(id: String, state: TransferState, error: String?, updatedAt: Long)

    @Query(
        """UPDATE transfers SET state = :completed, transferredBytes = sizeBytes,
           completedAt = :completedAt, updatedAt = :completedAt WHERE id = :id"""
    )
    suspend fun setCompleted(
        id: String,
        completedAt: Long,
        completed: TransferState = TransferState.COMPLETED
    )

    @Query("UPDATE transfers SET state = 'QUEUED', telegramFileId = NULL WHERE state = 'RUNNING'")
    suspend fun requeueRunning()

    @Query(
        """UPDATE transfers SET state = 'QUEUED', telegramFileId = NULL
           WHERE id = :id AND state = 'RUNNING'"""
    )
    suspend fun requeueIfRunning(id: String)

    @Query(
        """UPDATE transfers SET state = 'QUEUED', telegramFileId = NULL
           WHERE state = 'RUNNING' AND type = 'BACKUP'"""
    )
    suspend fun requeueRunningBackups(): Int

    @Query("SELECT * FROM transfers WHERE type = 'BACKUP' AND state IN ('QUEUED', 'PAUSED') AND chatId = :chatId")
    suspend fun waitingBackups(chatId: Long): List<TransferEntity>

    @Query("DELETE FROM transfers WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM transfers WHERE fileId IN (:fileIds)")
    suspend fun deleteForFiles(fileIds: List<String>)

    @Query(
        """SELECT DISTINCT backupSessionId FROM transfers
           WHERE fileId IN (:fileIds) AND backupSessionId IS NOT NULL"""
    )
    suspend fun sessionsForFiles(fileIds: List<String>): List<String>

    @Query(
        """DELETE FROM transfers
           WHERE state IN ('COMPLETED', 'CANCELLED') AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)"""
    )
    suspend fun clearFinished(chatId: Long?)

    @Query(
        """UPDATE transfers SET state = 'PAUSED', updatedAt = :now
           WHERE state IN ('QUEUED', 'RUNNING') AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)"""
    )
    suspend fun pauseAll(now: Long, chatId: Long?): Int

    @Query(
        """UPDATE transfers SET state = 'QUEUED', updatedAt = :now
           WHERE state = 'PAUSED' AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)"""
    )
    suspend fun resumeAll(now: Long, chatId: Long?): Int

    @Query(
        """UPDATE transfers SET state = 'CANCELLED', updatedAt = :now
           WHERE state IN ('QUEUED', 'RUNNING', 'PAUSED', 'FAILED')
           AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)"""
    )
    suspend fun cancelAll(now: Long, chatId: Long?): Int

    @Query(
        """UPDATE transfers SET state = 'CANCELLED', updatedAt = :now
           WHERE state IN ('QUEUED', 'RUNNING', 'PAUSED', 'FAILED') AND chatId = :chatId"""
    )
    suspend fun cancelDrive(chatId: Long, now: Long)

    @Query(
        """SELECT COUNT(*) AS count, COALESCE(SUM(sizeBytes), 0) AS totalBytes,
                  COALESCE(SUM(MIN(transferredBytes, sizeBytes)), 0) AS doneBytes
             FROM transfers
            WHERE state IN ('QUEUED', 'RUNNING') AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)"""
    )
    fun observeActiveTotals(chatId: Long?): Flow<TransferTotals>

    @Query(
        """UPDATE transfers SET state = 'QUEUED', transferredBytes = 0, errorMessage = NULL, updatedAt = :now
           WHERE state = 'FAILED' AND (:chatId IS NULL OR chatId IS NULL OR chatId = :chatId)"""
    )
    suspend fun retryFailed(now: Long, chatId: Long?): Int

    @Query("SELECT * FROM transfers WHERE backupSessionId = :sessionId")
    suspend fun bySession(sessionId: String): List<TransferEntity>
}
