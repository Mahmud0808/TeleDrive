package com.drdisagree.teledrive.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Update
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.data.local.entity.AlbumSummary
import com.drdisagree.teledrive.data.local.entity.DriveFileStates
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.data.local.entity.GalleryDayRow
import com.drdisagree.teledrive.data.local.entity.GalleryRowEntity
import com.drdisagree.teledrive.data.local.entity.HomeAggregates
import com.drdisagree.teledrive.data.local.entity.LocalCopyRef
import com.drdisagree.teledrive.data.local.entity.NamedLocalCopy
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import kotlinx.coroutines.flow.Flow

private const val SENT_PARTS =
    "(SELECT COUNT(*) FROM file_parts WHERE fileId = files.id AND file_parts.messageId IS NOT NULL)"

private const val EVERY_PART_SENT =
    "CASE partCount WHEN 0 THEN $SENT_PARTS = 0 WHEN 1 THEN 1 ELSE $SENT_PARTS >= partCount END"

@Dao
interface FileDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(file: FileEntity)

    @Update
    suspend fun update(file: FileEntity)

    @Query(
        """SELECT * FROM files
            WHERE sizeBytes = :sizeBytes AND chatId IS :chatId
              AND trashedAt IS NULL AND contentHash IS NOT NULL
              AND messageId IS NOT NULL"""
    )
    suspend fun liveMatchesBySize(sizeBytes: Long, chatId: Long?): List<FileEntity>

    @Query(
        """WITH RECURSIVE $HIDDEN_TREE, $ARCHIVED_TREE
           SELECT category, COUNT(*) AS fileCount, SUM(sizeBytes) AS totalBytes
             FROM files
            WHERE chatId IS :chatId AND trashedAt IS NULL AND messageId IS NOT NULL
              AND isHidden = 0 AND isArchived = 0
              AND (folderId IS NULL OR folderId NOT IN (SELECT id FROM hidden_folders))
              AND (folderId IS NULL OR folderId NOT IN (SELECT id FROM archived_folders))
            GROUP BY category
            ORDER BY totalBytes DESC"""
    )
    fun observeUsageByCategory(chatId: Long?): Flow<List<CategoryUsage>>

    @Query(
        """SELECT folderId, SUM(sizeBytes) AS sizeBytes FROM files
           WHERE folderId IS NOT NULL AND chatId IS :chatId AND trashedAt IS NULL
             AND (:showHidden = 1 OR isHidden = 0)
             AND (:showArchived = 1 OR isArchived = 0)
           GROUP BY folderId"""
    )
    fun observeFolderSizes(
        chatId: Long?,
        showHidden: Boolean,
        showArchived: Boolean
    ): Flow<List<FolderSize>>

    @Query(
        """WITH RECURSIVE $HIDDEN_TREE, $ARCHIVED_TREE,
           drive_files AS (
               SELECT messageId IS NOT NULL AS uploaded,
                      backupState = 'QUEUED' AS queued,
                      trashedAt IS NOT NULL AS trashed,
                      isHidden = 1 OR COALESCE(folderId, '') IN (SELECT id FROM hidden_folders) AS hidden,
                      isArchived = 1 OR COALESCE(folderId, '') IN (SELECT id FROM archived_folders) AS archived
                 FROM files WHERE chatId = :chatId
           ),
           finished_backups AS (
               SELECT fileId FROM transfers
                WHERE chatId = :chatId AND type = 'BACKUP' AND state = 'COMPLETED'
           )
           SELECT COUNT(*) AS total,
                  COALESCE(SUM(NOT trashed AND NOT hidden AND NOT archived), 0) AS visible,
                  COALESCE(SUM(trashed), 0) AS trashed,
                  COALESCE(SUM(hidden), 0) AS hidden,
                  COALESCE(SUM(archived), 0) AS archived,
                  COALESCE(SUM(uploaded), 0) AS uploaded,
                  COALESCE(SUM(queued), 0) AS queued,
                  (SELECT COUNT(*) FROM files WHERE chatId IS NOT :chatId) AS elsewhere,
                  (SELECT COUNT(*) FROM finished_backups) AS finishedBackups,
                  (SELECT COUNT(*) FROM finished_backups
                    WHERE fileId IS NULL OR fileId NOT IN (SELECT id FROM files)) AS finishedWithoutFile
             FROM drive_files"""
    )
    suspend fun driveFileStates(chatId: Long): DriveFileStates

    @Query("UPDATE files SET pendingPublish = 1 WHERE id IN (:ids)")
    suspend fun markPendingPublish(ids: List<String>)

    @Query("UPDATE files SET pendingPublish = 1 WHERE folderId IN (:folderIds)")
    suspend fun markPendingPublishInFolders(folderIds: List<String>)

    @Query("UPDATE files SET partCount = :partCount WHERE id = :id")
    suspend fun setPartCount(id: String, partCount: Int)

    @Query("UPDATE files SET pendingPublish = 0 WHERE id = :id")
    suspend fun clearPendingPublish(id: String)

    @Query("UPDATE files SET pendingPublish = 0 WHERE pendingPublish = 1 AND chatId = :chatId")
    suspend fun clearPendingPublishIn(chatId: Long)

    @Query("SELECT COUNT(*) FROM files WHERE pendingPublish = 1")
    suspend fun pendingPublishCount(): Int

    @Query("UPDATE files SET folderId = :to WHERE folderId = :from")
    suspend fun moveAllBetweenFolders(from: String, to: String)

    @Query("UPDATE files SET preTrashFolderId = :to WHERE preTrashFolderId = :from")
    suspend fun retargetTrashedBetweenFolders(from: String, to: String)

    @Query("SELECT COUNT(*) FROM files WHERE pendingPublish = 1 AND chatId IS :chatId")
    fun observePendingPublishCount(chatId: Long?): Flow<Int>

    @Query("SELECT * FROM files WHERE pendingPublish = 1 LIMIT :limit")
    suspend fun pendingPublish(limit: Int): List<FileEntity>

    @Query("SELECT * FROM files WHERE id = :id")
    suspend fun byId(id: String): FileEntity?

    @Query("SELECT * FROM files WHERE id = :id")
    fun observeById(id: String): Flow<FileEntity?>

    @Query("SELECT * FROM files WHERE id IN (:ids)")
    suspend fun byIds(ids: List<String>): List<FileEntity>

    @Query("SELECT * FROM files WHERE id IN (:ids)")
    fun observeByIds(ids: List<String>): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE localPath = :path AND chatId IS :chatId LIMIT 1")
    suspend fun byLocalPath(path: String, chatId: Long?): FileEntity?

    @Query(
        """SELECT * FROM files
           WHERE trashedAt IS NOT NULL AND name = :name AND sizeBytes = :sizeBytes
             AND chatId IS :chatId"""
    )
    suspend fun trashedMatches(
        name: String,
        sizeBytes: Long,
        chatId: Long?
    ): List<FileEntity>

    @RawQuery(observedEntities = [FileEntity::class, FolderEntity::class])
    fun pagingSource(query: RoomRawQuery): PagingSource<Int, FileEntity>

    @RawQuery(observedEntities = [FileEntity::class, FolderEntity::class])
    fun galleryPagingSource(query: RoomRawQuery): PagingSource<Int, GalleryRowEntity>

    @RawQuery(observedEntities = [FileEntity::class, FolderEntity::class])
    fun observeGalleryDays(query: RoomRawQuery): Flow<List<GalleryDayRow>>

    @RawQuery(observedEntities = [FileEntity::class, FolderEntity::class])
    fun observeMediaAlbums(query: RoomRawQuery): Flow<List<AlbumSummary>>

    @RawQuery(observedEntities = [FileEntity::class, FolderEntity::class])
    fun observeList(query: RoomRawQuery): Flow<List<FileEntity>>

    @RawQuery
    suspend fun idList(query: RoomRawQuery): List<String>

    @Query(
        """WITH RECURSIVE $HIDDEN_TREE, $ARCHIVED_TREE
           SELECT * FROM files
           WHERE trashedAt IS NULL AND chatId IS :chatId AND isHidden = 0 AND isArchived = 0
             AND (folderId IS NULL OR folderId NOT IN (SELECT id FROM hidden_folders))
             AND (folderId IS NULL OR folderId NOT IN (SELECT id FROM archived_folders))
           ORDER BY addedAt DESC, id ASC LIMIT :limit"""
    )
    fun observeRecent(limit: Int, chatId: Long?): Flow<List<FileEntity>>

    @Query(
        """SELECT * FROM files
           WHERE trashedAt IS NULL AND isFavorite = 1 AND chatId IS :chatId
           ORDER BY name COLLATE NOCASE ASC"""
    )
    fun observeFavorites(chatId: Long?): Flow<List<FileEntity>>

    @Query("UPDATE files SET chatId = :chatId WHERE chatId IS NULL")
    suspend fun claimUnownedRows(chatId: Long)

    @Query(
        """SELECT folderId AS folderId, chatId AS chatId FROM files
           WHERE folderId IS NOT NULL AND chatId IS NOT NULL AND trashedAt IS NULL
           GROUP BY folderId, chatId"""
    )
    suspend fun folderOwners(): List<FolderOwner>

    @Query("SELECT COUNT(*) FROM files WHERE trashedAt IS NULL AND chatId IS :chatId")
    suspend fun fileCount(chatId: Long?): Int

    @Query("DELETE FROM files WHERE chatId = :chatId AND localPath IS NULL")
    suspend fun deleteRemoteOnlyInChat(chatId: Long): Int

    @Query(
        """UPDATE files SET chatId = NULL, messageId = NULL, remoteFileId = NULL,
           remoteUniqueId = NULL, backupState = 'NONE' WHERE chatId = :chatId"""
    )
    suspend fun detachChat(chatId: Long): Int

    @Query(
        """SELECT * FROM files
           WHERE name = :name AND sizeBytes = :sizeBytes AND chatId IS :chatId
             AND messageId IS NOT NULL AND localPath IS NULL AND trashedAt IS NULL"""
    )
    suspend fun unlinkedRemoteMatches(
        name: String,
        sizeBytes: Long,
        chatId: Long?
    ): List<FileEntity>

    @Query("SELECT * FROM files WHERE remoteUniqueId IN (:uniqueIds)")
    suspend fun byRemoteUniqueIds(uniqueIds: List<String>): List<FileEntity>

    /**
     * One pass for every home screen number: separate observed queries each rescan the table on any
     * write.
     */
    @Query(
        """WITH RECURSIVE offline_folders(id) AS (
               SELECT id FROM folders WHERE isAvailableOffline = 1
               UNION
               SELECT folders.id FROM folders
               JOIN offline_folders ON folders.parentId = offline_folders.id
           )
           SELECT COUNT(*) AS total,
                  COALESCE(SUM(CASE WHEN messageId IS NOT NULL THEN sizeBytes END), 0)
                      AS remoteBytes,
                  COALESCE(SUM(CASE WHEN backupState = 'BACKED_UP' THEN 1 END), 0)
                      AS backedUp,
                  COALESCE(SUM(CASE WHEN backupState = 'QUEUED' THEN 1 END), 0) AS queued,
                  COALESCE(SUM(CASE WHEN backupState = 'FAILED' THEN 1 END), 0) AS failed,
                  COALESCE(SUM(
                      CASE WHEN localPath IS NOT NULL AND messageId IS NULL
                                AND backupState IN ('NONE', 'FAILED') THEN 1 END
                  ), 0) AS localOnly,
                  COALESCE(SUM(
                      CASE WHEN localPath IS NOT NULL
                                AND (isAvailableOffline = 1
                                     OR folderId IN (SELECT id FROM offline_folders))
                           THEN sizeBytes END
                  ), 0) AS offlineBytes
           FROM files
           WHERE trashedAt IS NULL AND chatId IS :chatId"""
    )
    fun observeHomeAggregates(chatId: Long?): Flow<HomeAggregates>

    @Query("UPDATE files SET name = :name, nameKey = :nameKey, modifiedAt = :modifiedAt WHERE id = :id")
    suspend fun rename(id: String, name: String, nameKey: String, modifiedAt: Long)

    @Query("UPDATE files SET sizeBytes = :sizeBytes WHERE id = :id")
    suspend fun setSize(id: String, sizeBytes: Long)

    @Query("UPDATE files SET category = :category WHERE id = :id")
    suspend fun setCategory(id: String, category: FileCategory)

    @Query("UPDATE files SET folderId = :folderId, modifiedAt = :modifiedAt WHERE id IN (:ids)")
    suspend fun move(ids: List<String>, folderId: String?, modifiedAt: Long)

    @Query("UPDATE files SET isFavorite = :favorite WHERE id IN (:ids)")
    suspend fun setFavorite(ids: List<String>, favorite: Boolean)

    @Query(
        """WITH RECURSIVE offline_folders(id) AS (
               SELECT id FROM folders WHERE isAvailableOffline = 1
               UNION
               SELECT folders.id FROM folders
               JOIN offline_folders ON folders.parentId = offline_folders.id
           )
           SELECT EXISTS(
               SELECT 1 FROM files
               WHERE id = :id
                 AND (isAvailableOffline = 1
                      OR (folderId IS NOT NULL
                          AND folderId IN (SELECT id FROM offline_folders)))
           )"""
    )
    suspend fun isKeptOffline(id: String): Boolean

    @Query(
        """WITH RECURSIVE offline_folders(id) AS (
               SELECT id FROM folders WHERE isAvailableOffline = 1
               UNION
               SELECT folders.id FROM folders
               JOIN offline_folders ON folders.parentId = offline_folders.id
           )
           SELECT id FROM files
           WHERE id IN (:ids)
             AND (isAvailableOffline = 1
                  OR (folderId IS NOT NULL
                      AND folderId IN (SELECT id FROM offline_folders)))"""
    )
    suspend fun keptOfflineIds(ids: List<String>): List<String>

    @Query(
        """WITH RECURSIVE offline_folders(id) AS (
               SELECT id FROM folders WHERE isAvailableOffline = 1
               UNION
               SELECT folders.id FROM folders
               JOIN offline_folders ON folders.parentId = offline_folders.id
           )
           SELECT id FROM files
           WHERE localPath IS NULL
             AND messageId IS NOT NULL
             AND trashedAt IS NULL
             AND chatId IS :chatId
             AND (isAvailableOffline = 1
                  OR (folderId IS NOT NULL
                      AND folderId IN (SELECT id FROM offline_folders)))"""
    )
    fun observeAvailableOfflineMissingIds(chatId: Long?): Flow<List<String>>

    @Query("UPDATE files SET contentHash = :contentHash WHERE id = :id")
    suspend fun setContentHash(id: String, contentHash: String)

    @Query("UPDATE files SET iconFileId = :iconFileId WHERE id = :id")
    suspend fun setIconFileId(id: String, iconFileId: String?)

    @Query("UPDATE files SET remoteFileId = :remoteFileId WHERE id = :id")
    suspend fun setRemoteFileId(id: String, remoteFileId: String)

    @Query("SELECT iconFileId FROM files WHERE iconFileId IN (:iconFileIds)")
    suspend fun iconReferences(iconFileIds: List<String>): List<String>

    @Query("UPDATE files SET isAvailableOffline = :available WHERE id IN (:ids)")
    suspend fun setAvailableOffline(ids: List<String>, available: Boolean)

    @Query("UPDATE files SET isHidden = :hidden WHERE id IN (:ids)")
    suspend fun setHidden(ids: List<String>, hidden: Boolean)

    @Query("UPDATE files SET isArchived = :archived WHERE id IN (:ids)")
    suspend fun setArchived(ids: List<String>, archived: Boolean)

    @Query("UPDATE files SET backupState = :state WHERE id = :id")
    suspend fun setBackupState(id: String, state: BackupState)

    @Query("UPDATE files SET backupState = :state WHERE id IN (:ids)")
    suspend fun setBackupStates(ids: List<String>, state: BackupState)

    /**
     * Only local-only rows are downgraded, so a file is never shown unsaved while its copy is in
     * the channel.
     */
    @Query("UPDATE files SET backupState = :state WHERE id = :id AND messageId IS NULL")
    suspend fun setBackupStateIfLocalOnly(id: String, state: BackupState)

    @Query(
        """UPDATE files SET backupState = 'BACKED_UP'
           WHERE messageId IS NOT NULL
             AND backupState NOT IN ('BACKED_UP', 'UPLOADING')"""
    )
    suspend fun repairBackedUpStates(): Int

    @Query(
        """UPDATE files SET backupState = 'NONE'
           WHERE backupState IN ('QUEUED', 'UPLOADING')
             AND id NOT IN (
                 SELECT fileId FROM transfers
                  WHERE fileId IS NOT NULL
                    AND state IN ('QUEUED', 'RUNNING', 'PAUSED')
             )"""
    )
    suspend fun clearStaleQueuedStates(): Int

    @Query(
        """UPDATE files SET backupState = 'NONE'
           WHERE backupState = 'FAILED'
             AND id NOT IN (
                 SELECT fileId FROM transfers
                  WHERE fileId IS NOT NULL AND state = 'FAILED'
             )"""
    )
    suspend fun clearStaleFailedStates(): Int

    @Query(
        """SELECT DISTINCT folderId FROM files
           WHERE folderId IS NOT NULL AND messageId IS NULL AND trashedAt IS NULL
             AND id IN (
                 SELECT fileId FROM transfers
                  WHERE fileId IS NOT NULL
                    AND backupSessionId IS NOT NULL
                    AND state = 'CANCELLED'
             )
             AND id NOT IN (
                 SELECT fileId FROM transfers
                  WHERE fileId IS NOT NULL AND state != 'CANCELLED'
             )"""
    )
    suspend fun cancelledBackupFolderIds(): List<String>

    @Query(
        """DELETE FROM files
           WHERE messageId IS NULL AND trashedAt IS NULL
             AND id IN (
                 SELECT fileId FROM transfers
                  WHERE fileId IS NOT NULL
                    AND backupSessionId IS NOT NULL
                    AND state = 'CANCELLED'
             )
             AND id NOT IN (
                 SELECT fileId FROM transfers
                  WHERE fileId IS NOT NULL AND state != 'CANCELLED'
             )"""
    )
    suspend fun deleteCancelledBackupEntries(): Int

    @Query(
        """UPDATE files SET chatId = :chatId, messageId = :messageId,
           remoteFileId = :remoteFileId, remoteUniqueId = :remoteUniqueId,
           iconFileId = COALESCE(:iconFileId, iconFileId),
           isEncrypted = :encrypted,
           backupState = :state WHERE id = :id"""
    )
    suspend fun setRemoteMapping(
        id: String,
        chatId: Long?,
        messageId: Long?,
        remoteFileId: String?,
        remoteUniqueId: String?,
        state: BackupState,
        encrypted: Boolean,
        iconFileId: String? = null
    )

    @Query(
        """UPDATE files
           SET messageId = NULL, remoteFileId = NULL, remoteUniqueId = NULL,
               backupState = 'NONE'
           WHERE id = :id"""
    )
    suspend fun detachRemote(id: String)

    @Query(
        """DELETE FROM files
           WHERE id IN (:ids) AND messageId IS NULL AND trashedAt IS NULL AND addedAt >= :addedSince
             AND id NOT IN (SELECT fileId FROM transfers WHERE fileId IS NOT NULL)"""
    )
    suspend fun deleteUnqueued(ids: List<String>, addedSince: Long): Int

    @Query("UPDATE files SET remoteBase = :remoteBase WHERE id = :id")
    suspend fun setRemoteBase(id: String, remoteBase: String?)

    @Query("UPDATE files SET localPath = :localPath WHERE id = :id")
    suspend fun setLocalPath(id: String, localPath: String?)

    @Query(
        """SELECT id, name, localPath FROM files
           WHERE mimeType = '${MimeTypes.TRANSPORT_STREAM}' AND localPath IS NOT NULL"""
    )
    suspend fun localTransportStreams(): List<NamedLocalCopy>

    @Query("UPDATE files SET mimeType = :mimeType, category = :category WHERE id IN (:ids)")
    suspend fun setType(ids: List<String>, mimeType: String, category: FileCategory)

    @Query("UPDATE files SET mimeType = :mimeType, category = :category WHERE mimeType IN (:from)")
    suspend fun replaceType(from: List<String>, mimeType: String, category: FileCategory): Int

    @Query("UPDATE files SET localPath = NULL WHERE id IN (:ids)")
    suspend fun clearLocalPaths(ids: List<String>)

    @Query(
        """UPDATE files SET trashedAt = :trashedAt, preTrashFolderId = folderId, folderId = NULL
           WHERE id IN (:ids)"""
    )
    suspend fun moveToTrash(ids: List<String>, trashedAt: Long)

    @Query(
        """UPDATE files SET folderId = preTrashFolderId, trashedAt = NULL, preTrashFolderId = NULL
           WHERE id IN (:ids)"""
    )
    suspend fun restoreFromTrash(ids: List<String>)

    @Query(
        """SELECT * FROM files
           WHERE trashedAt IS NOT NULL AND chatId IS :chatId
             AND (preTrashFolderId IS NULL
                  OR preTrashFolderId NOT IN
                     (SELECT id FROM folders WHERE trashedAt IS NOT NULL))
           ORDER BY trashedAt DESC"""
    )
    fun observeTrashRoots(chatId: Long?): Flow<List<FileEntity>>

    @Query(
        """SELECT * FROM files
           WHERE trashedAt IS NOT NULL AND preTrashFolderId IN (:folderIds)
             AND (chatId IS :chatId OR chatId IS NULL)"""
    )
    suspend fun trashedInFolders(folderIds: List<String>, chatId: Long?): List<FileEntity>

    @Query(
        """SELECT preTrashFolderId AS parentId, COUNT(*) AS childCount FROM files
           WHERE trashedAt IS NOT NULL AND preTrashFolderId IN (:folderIds)
             AND (chatId IS :chatId OR chatId IS NULL)
           GROUP BY preTrashFolderId"""
    )
    suspend fun trashedFileCounts(folderIds: List<String>, chatId: Long?): List<TrashChildCount>

    @Query(
        """SELECT * FROM files WHERE trashedAt IS NOT NULL AND trashedAt < :threshold
             AND (chatId IS NULL OR chatId NOT IN
                 (SELECT chatId FROM storage_channels WHERE access != 'OWNER'))"""
    )
    suspend fun trashOlderThan(threshold: Long): List<FileEntity>

    @Query("SELECT * FROM files WHERE trashedAt IS NOT NULL AND chatId IS :chatId")
    suspend fun trashInChat(chatId: Long?): List<FileEntity>

    @Query("DELETE FROM files WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query(
        """SELECT * FROM files
           WHERE folderId = :folderId AND trashedAt IS NULL
             AND (chatId IS :chatId OR chatId IS NULL)"""
    )
    suspend fun filesInFolder(folderId: String, chatId: Long?): List<FileEntity>

    @Query(
        """SELECT files.* FROM files
           JOIN folders ON folders.id = COALESCE(files.folderId, files.preTrashFolderId)
           WHERE files.chatId IS NOT NULL AND folders.chatId IS NOT NULL
             AND files.chatId != folders.chatId"""
    )
    suspend fun strayFiles(): List<FileEntity>

    @Query("UPDATE files SET preTrashFolderId = :folderId WHERE id = :id")
    suspend fun setPreTrashFolder(id: String, folderId: String?)

    @Query("SELECT COUNT(*) FROM files WHERE folderId = :folderId OR preTrashFolderId = :folderId")
    suspend fun countInFolder(folderId: String): Int

    @Query("SELECT * FROM files WHERE messageId IS NOT NULL")
    suspend fun filesWithRemote(): List<FileEntity>

    @Query("SELECT localPath FROM files WHERE localPath IS NOT NULL")
    suspend fun allLocalPaths(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM files WHERE localPath = :path)")
    suspend fun isLocalPathLinked(path: String): Boolean

    @Query(
        """WITH RECURSIVE offline_folders(id) AS (
               SELECT id FROM folders WHERE isAvailableOffline = 1
               UNION
               SELECT folders.id FROM folders
               JOIN offline_folders ON folders.parentId = offline_folders.id
           )
           SELECT COALESCE(SUM(sizeBytes), 0) FROM files
           WHERE localPath IS NOT NULL
             AND messageId IS NOT NULL
             AND backupState = 'BACKED_UP'
             AND $EVERY_PART_SENT
             AND chatId IS :chatId
             AND isAvailableOffline = 0
             AND (folderId IS NULL OR folderId NOT IN (SELECT id FROM offline_folders))"""
    )
    fun observeReclaimableBytes(chatId: Long?): Flow<Long>

    @Query(
        """WITH RECURSIVE offline_folders(id) AS (
               SELECT id FROM folders WHERE isAvailableOffline = 1
               UNION
               SELECT folders.id FROM folders
               JOIN offline_folders ON folders.parentId = offline_folders.id
           )
           SELECT id FROM files
           WHERE localPath IS NOT NULL
             AND messageId IS NOT NULL
             AND backupState = 'BACKED_UP'
             AND $EVERY_PART_SENT
             AND chatId IS :chatId
             AND isAvailableOffline = 0
             AND (folderId IS NULL OR folderId NOT IN (SELECT id FROM offline_folders))"""
    )
    suspend fun reclaimableFileIds(chatId: Long?): List<String>

    @Query(
        """WITH RECURSIVE offline_folders(id) AS (
               SELECT id FROM folders WHERE isAvailableOffline = 1
               UNION
               SELECT folders.id FROM folders
               JOIN offline_folders ON folders.parentId = offline_folders.id
           )
           SELECT id, localPath FROM files
           WHERE localPath IS NOT NULL
             AND messageId IS NOT NULL
             AND backupState = 'BACKED_UP'
             AND $EVERY_PART_SENT
             AND isAvailableOffline = 0
             AND (folderId IS NULL OR folderId NOT IN (SELECT id FROM offline_folders))"""
    )
    suspend fun reclaimableLocalCopies(): List<LocalCopyRef>

    @Query("SELECT id FROM files WHERE id IN (:ids) AND messageId IS NOT NULL AND $EVERY_PART_SENT")
    suspend fun fullySentIds(ids: List<String>): List<String>

    /** A backup scan only walks device folders, so these need queueing by id. */
    @Query(
        """SELECT id FROM files
           WHERE trashedAt IS NULL
             AND localPath IS NOT NULL
             AND messageId IS NULL
             AND backupState IN ('NONE', 'FAILED')
             AND chatId IS :chatId"""
    )
    suspend fun localOnlyFileIds(chatId: Long?): List<String>

    @Query(
        """SELECT id FROM files
           WHERE trashedAt IS NULL
             AND localPath IS NULL
             AND messageId IS NULL
             AND remoteFileId IS NULL
             AND backupState != 'BACKED_UP'
             AND chatId = :chatId"""
    )
    suspend fun fileIdsWithoutCopy(chatId: Long): List<String>

    @Query(
        """SELECT id, localPath FROM files
           WHERE messageId IS NULL
             AND remoteFileId IS NULL
             AND localPath IS NOT NULL
             AND id NOT IN (
                 SELECT fileId FROM transfers
                  WHERE fileId IS NOT NULL AND state = 'RUNNING'
             )"""
    )
    suspend fun unsentLocalCopies(): List<LocalCopyRef>

    @Query(
        """SELECT id FROM files
           WHERE trashedAt IS NULL
             AND messageId IS NULL
             AND backupState = 'QUEUED'
             AND chatId IS :chatId
             AND id NOT IN (
               SELECT fileId FROM transfers
               WHERE state IN ('QUEUED', 'RUNNING', 'PAUSED')
             )"""
    )
    suspend fun queuedWithoutTransferFileIds(chatId: Long?): List<String>

    @Query("SELECT name FROM files WHERE folderId IS :folderId AND trashedAt IS NULL")
    suspend fun namesInFolder(folderId: String?): List<String>

    @Query(
        """SELECT id FROM files
           WHERE folderId IS :folderId AND trashedAt IS NULL AND chatId IS :chatId
             AND name = :name COLLATE NOCASE"""
    )
    suspend fun idsNamedInFolder(folderId: String?, name: String, chatId: Long?): List<String>

    @Query(
        """SELECT name FROM files
           WHERE folderId IS :folderId AND trashedAt IS NULL AND id != :excludeId"""
    )
    suspend fun namesInFolderExcluding(folderId: String?, excludeId: String): List<String>
}
