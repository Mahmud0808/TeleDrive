package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.drdisagree.teledrive.data.local.entity.IgnoredFileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IgnoreDao {

    @Query(
        """SELECT * FROM ignored_files
            WHERE chatId IS :chatId AND removedAt IS NULL ORDER BY createdAt DESC"""
    )
    fun observeAll(chatId: Long?): Flow<List<IgnoredFileEntity>>

    /** Active entries only; this is what decides whether a file uploads. */
    @Query("SELECT * FROM ignored_files WHERE chatId IS :chatId AND removedAt IS NULL")
    suspend fun all(chatId: Long?): List<IgnoredFileEntity>

    /** Active entries and tombstones, for syncing. */
    @Query("SELECT * FROM ignored_files WHERE chatId IS :chatId")
    suspend fun everything(chatId: Long?): List<IgnoredFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: IgnoredFileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<IgnoredFileEntity>)

    @Query(
        """UPDATE ignored_files
            SET removedAt = :now, updatedAt = :now, pendingPublish = 1
            WHERE chatId IS :chatId AND removedAt IS NULL
              AND ((:path IS NOT NULL AND path = :path) OR (name = :name AND sizeBytes = :sizeBytes))"""
    )
    suspend fun removeMatching(chatId: Long?, path: String?, name: String, sizeBytes: Long, now: Long): Int

    @Query(
        """UPDATE ignored_files
            SET removedAt = :now, updatedAt = :now, pendingPublish = 1
            WHERE chatId IS :chatId AND removedAt IS NULL
              AND path = :path AND sizeBytes = :pathOnlySize"""
    )
    suspend fun removePathOnly(chatId: Long?, path: String, pathOnlySize: Long, now: Long): Int

    @Query("UPDATE ignored_files SET pendingPublish = 1 WHERE id IN (:ids)")
    suspend fun markPending(ids: List<String>)

    @Query(
        """UPDATE ignored_files SET pendingPublish = 0
            WHERE chatId IS :chatId AND pendingPublish = 1 AND updatedAt <= :publishedUpTo"""
    )
    suspend fun clearPending(chatId: Long?, publishedUpTo: Long)

    @Query("SELECT COUNT(*) FROM ignored_files WHERE chatId IS :chatId AND pendingPublish = 1")
    suspend fun pendingCount(chatId: Long?): Int

    @Query(
        """DELETE FROM ignored_files
            WHERE chatId IS :chatId AND removedAt IS NOT NULL AND removedAt < :cutoff
              AND pendingPublish = 0"""
    )
    suspend fun pruneRemoved(chatId: Long?, cutoff: Long)

    @Query("DELETE FROM ignored_files WHERE chatId IS :chatId")
    suspend fun clear(chatId: Long?)

    @Query("SELECT COUNT(*) FROM ignored_files WHERE chatId IS :chatId AND removedAt IS NULL")
    suspend fun count(chatId: Long?): Int
}
