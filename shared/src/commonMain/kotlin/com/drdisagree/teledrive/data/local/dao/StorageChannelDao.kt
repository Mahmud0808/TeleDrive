package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import kotlinx.coroutines.flow.Flow

@Dao
interface StorageChannelDao {

    @Query("SELECT * FROM storage_channels ORDER BY lastOpenedAt DESC")
    fun observeAll(): Flow<List<StorageChannelEntity>>

    @Query("SELECT * FROM storage_channels ORDER BY lastOpenedAt DESC")
    suspend fun all(): List<StorageChannelEntity>

    @Query("SELECT * FROM storage_channels WHERE chatId = :chatId")
    suspend fun byId(chatId: Long): StorageChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(channel: StorageChannelEntity)

    @Query("UPDATE storage_channels SET title = :title WHERE chatId = :chatId")
    suspend fun setTitle(chatId: Long, title: String)

    @Query("SELECT chatId, access FROM storage_channels WHERE access != 'OWNER'")
    suspend fun guestDrives(): List<DriveAccessRow>

    @Query("UPDATE storage_channels SET access = :access WHERE chatId = :chatId")
    suspend fun setAccess(chatId: Long, access: DriveAccess)

    @Query("UPDATE storage_channels SET backupFolders = :folders WHERE chatId = :chatId")
    suspend fun setBackupFolders(chatId: Long, folders: String)

    @Query("UPDATE storage_channels SET pausedBackupFolders = :folders WHERE chatId = :chatId")
    suspend fun setPausedBackupFolders(chatId: Long, folders: String)

    @Query("UPDATE storage_channels SET replacingBackupFolders = :folders WHERE chatId = :chatId")
    suspend fun setReplacingBackupFolders(chatId: Long, folders: String)

    @Query("UPDATE storage_channels SET backupPaused = :paused WHERE chatId = :chatId")
    suspend fun setBackupPaused(chatId: Long, paused: Boolean)

    @Query("SELECT chatId FROM storage_channels WHERE ownKey = 1")
    suspend fun ownKeyChatIds(): List<Long>

    @Query("UPDATE storage_channels SET ownKey = :ownKey WHERE chatId = :chatId")
    suspend fun setOwnKey(chatId: Long, ownKey: Boolean)

    @Query("SELECT chatId FROM storage_channels WHERE sharedKey = 1")
    suspend fun sharedKeyChatIds(): List<Long>

    @Query("UPDATE storage_channels SET sharedKey = 1 WHERE chatId = :chatId AND ownKey = 0")
    suspend fun setSharedKey(chatId: Long)

    @Query(
        """UPDATE storage_channels SET sharedKey = 1
           WHERE ownKey = 0 AND encryptUploads IS NULL AND access = 'OWNER'"""
    )
    suspend fun shareKeyWithUntouchedDrives()

    @Query("UPDATE storage_channels SET encryptUploads = :encrypt WHERE chatId = :chatId")
    suspend fun setEncryptUploads(chatId: Long, encrypt: Boolean?)

    @Query("UPDATE storage_channels SET remoteFileCount = :count WHERE chatId = :chatId")
    suspend fun setRemoteFileCount(chatId: Long, count: Int)

    @Query(
        """UPDATE storage_channels SET fileSortField = :field, fileSortDirection = :direction
           WHERE chatId = :chatId"""
    )
    suspend fun setFileSort(chatId: Long, field: FileSortField, direction: SortDirection): Int

    @Query(
        """UPDATE storage_channels SET folderSortField = :field, folderSortDirection = :direction
           WHERE chatId = :chatId"""
    )
    suspend fun setFolderSort(chatId: Long, field: FileSortField, direction: SortDirection): Int

    @Query("UPDATE storage_channels SET defaultsSeeded = 1 WHERE chatId = :chatId")
    suspend fun markDefaultsSeeded(chatId: Long)

    @Query("UPDATE storage_channels SET photoPath = :path WHERE chatId = :chatId")
    suspend fun setPhotoPath(chatId: Long, path: String?)

    @Query("UPDATE storage_channels SET lastOpenedAt = :openedAt WHERE chatId = :chatId")
    suspend fun touch(chatId: Long, openedAt: Long)

    @Query("DELETE FROM storage_channels WHERE chatId = :chatId")
    suspend fun delete(chatId: Long)

    @Query("SELECT id FROM files WHERE chatId = :chatId")
    suspend fun fileIds(chatId: Long): List<String>

    @Query("SELECT localPath FROM files WHERE chatId = :chatId AND localPath IS NOT NULL")
    suspend fun localPaths(chatId: Long): List<String>

    @Query("DELETE FROM files WHERE chatId = :chatId")
    suspend fun deleteFiles(chatId: Long)

    @Query("DELETE FROM folders WHERE chatId = :chatId")
    suspend fun deleteFolders(chatId: Long)

    @Query("SELECT COUNT(*) FROM files WHERE chatId = :chatId AND trashedAt IS NULL")
    suspend fun fileCount(chatId: Long): Int

    @Query(
        """SELECT COALESCE(SUM(sizeBytes), 0) FROM files
           WHERE chatId = :chatId AND trashedAt IS NULL AND messageId IS NOT NULL"""
    )
    suspend fun storedBytes(chatId: Long): Long
}
