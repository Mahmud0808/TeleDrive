package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.drdisagree.teledrive.data.local.entity.FolderTombstoneEntity

@Dao
interface FolderTombstoneDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tombstones: List<FolderTombstoneEntity>)

    @Query("SELECT * FROM folder_tombstones")
    suspend fun all(): List<FolderTombstoneEntity>

    @Query("SELECT * FROM folder_tombstones WHERE chatId IS :chatId")
    suspend fun inChat(chatId: Long?): List<FolderTombstoneEntity>

    @Query("SELECT id FROM folder_tombstones WHERE id = :id LIMIT 1")
    suspend fun idIfDeleted(id: String): String?

    @Query("DELETE FROM folder_tombstones WHERE chatId IS :chatId AND id IN (:ids)")
    suspend fun delete(chatId: Long?, ids: List<String>)

    @Query("SELECT id FROM folder_tombstones WHERE pendingPublish = 1")
    suspend fun pendingIds(): List<String>

    @Query("UPDATE folder_tombstones SET pendingPublish = 0")
    suspend fun clearPendingPublish()

    @Query("DELETE FROM folder_tombstones WHERE deletedAt < :threshold")
    suspend fun deleteOlderThan(threshold: Long)
}
