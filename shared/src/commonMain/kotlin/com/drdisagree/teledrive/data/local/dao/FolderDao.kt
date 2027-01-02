package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity)

    @Update
    suspend fun update(folder: FolderEntity)

    @Query("UPDATE folders SET pendingPublish = 1")
    suspend fun markPendingPublish()

    @Query("UPDATE folders SET pendingPublish = 0")
    suspend fun clearPendingPublish()

    @Query(
        """SELECT (SELECT COUNT(*) FROM folders WHERE pendingPublish = 1) +
                  (SELECT COUNT(*) FROM folder_tombstones WHERE pendingPublish = 1)"""
    )
    suspend fun pendingPublishCount(): Int

    @Query("UPDATE folders SET parentId = :to, changedAt = :changedAt WHERE parentId = :from")
    suspend fun reparentChildren(from: String, to: String, changedAt: Long)

    @Query(
        """UPDATE folders SET preTrashParentId = :to, changedAt = :changedAt
           WHERE preTrashParentId = :from"""
    )
    suspend fun retargetTrashedChildren(from: String, to: String, changedAt: Long)

    @Query(
        """SELECT (SELECT COUNT(*) FROM folders WHERE pendingPublish = 1 AND chatId IS :chatId) +
                  (SELECT COUNT(*) FROM folder_tombstones WHERE pendingPublish = 1 AND chatId IS :chatId)"""
    )
    fun observePendingPublishCount(chatId: Long?): Flow<Int>

    @Query(
        """SELECT (SELECT COUNT(*) FROM folders WHERE pendingPublish = 1 AND chatId IS :chatId) +
                  (SELECT COUNT(*) FROM folder_tombstones WHERE pendingPublish = 1 AND chatId IS :chatId)"""
    )
    suspend fun pendingPublishCount(chatId: Long?): Int

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun byId(id: String): FolderEntity?

    @Query(
        """SELECT folders.*,
                  (SELECT COUNT(*) FROM files
                    WHERE files.folderId = folders.id AND files.trashedAt IS NULL
                      AND files.isHidden = 0 AND files.isArchived = 0) AS fileCount,
                  (SELECT COUNT(*) FROM folders AS child
                    WHERE child.parentId = folders.id AND child.trashedAt IS NULL
                      AND child.isHidden = 0 AND child.isArchived = 0) AS folderCount
             FROM folders
            WHERE id = :id"""
    )
    suspend fun byIdWithCount(id: String): FolderWithCount?

    @Query("SELECT * FROM folders WHERE id = :id")
    fun observeById(id: String): Flow<FolderEntity?>

    @Query(
        """WITH RECURSIVE up(id, depth) AS (
               SELECT id, 0 FROM folders WHERE id = :id
               UNION ALL
               SELECT folders.parentId, up.depth + 1 FROM folders
               JOIN up ON folders.id = up.id
               WHERE folders.parentId IS NOT NULL AND up.depth < 64
           )
           SELECT folders.* FROM folders JOIN up ON folders.id = up.id
           ORDER BY up.depth DESC"""
    )
    fun observePath(id: String): Flow<List<FolderEntity>>

    @Query(
        """SELECT folders.*,
                  (SELECT COUNT(*) FROM files
                    WHERE files.folderId = folders.id AND files.trashedAt IS NULL
                      AND files.chatId IS :chatId
                      AND (:showHidden = 1 OR files.isHidden = 0)
                      AND (:showArchived = 1 OR files.isArchived = 0)) AS fileCount,
                  (SELECT COUNT(*) FROM folders AS child
                    WHERE child.parentId = folders.id AND child.trashedAt IS NULL
                      AND child.chatId IS :chatId
                      AND (:showHidden = 1 OR child.isHidden = 0)
                      AND (:showArchived = 1 OR child.isArchived = 0)) AS folderCount
             FROM folders
            WHERE parentId IS :parentId AND chatId IS :chatId AND trashedAt IS NULL
              AND (:showHidden = 1 OR isHidden = 0)
              AND (:showArchived = 1 OR isArchived = 0)
            ORDER BY name COLLATE NOCASE ASC"""
    )
    fun observeChildrenWithCountsScoped(
        parentId: String?,
        chatId: Long?,
        showHidden: Boolean,
        showArchived: Boolean
    ): Flow<List<FolderWithCount>>

    @Query(
        """WITH RECURSIVE $HIDDEN_TREE, $ARCHIVED_TREE,
           scope_folders(id) AS (
               SELECT id FROM folders WHERE parentId = :underId
               UNION
               SELECT folders.id FROM folders JOIN scope_folders ON folders.parentId = scope_folders.id
           )
           SELECT folders.*,
                  (SELECT COUNT(*) FROM files
                    WHERE files.folderId = folders.id AND files.trashedAt IS NULL
                      AND files.chatId IS :chatId
                      AND (:showHidden = 1 OR files.isHidden = 0)
                      AND (:showArchived = 1 OR files.isArchived = 0)) AS fileCount,
                  (SELECT COUNT(*) FROM folders AS child
                    WHERE child.parentId = folders.id AND child.trashedAt IS NULL
                      AND child.chatId IS :chatId
                      AND (:showHidden = 1 OR child.isHidden = 0)
                      AND (:showArchived = 1 OR child.isArchived = 0)) AS folderCount
             FROM folders
            WHERE chatId IS :chatId AND trashedAt IS NULL
              AND name LIKE :pattern ESCAPE '\'
              AND (:underId IS NULL OR id IN (SELECT id FROM scope_folders))
              AND (:showHidden = 1 OR id NOT IN (SELECT id FROM hidden_folders))
              AND (:showArchived = 1 OR id NOT IN (SELECT id FROM archived_folders))
            ORDER BY name COLLATE NOCASE ASC
            LIMIT :limit"""
    )
    fun observeMatchingWithCountsScoped(
        pattern: String,
        chatId: Long?,
        showHidden: Boolean,
        showArchived: Boolean,
        limit: Int,
        underId: String? = null
    ): Flow<List<FolderWithCount>>

    @Query(
        """SELECT id, parentId FROM folders
           WHERE chatId IS :chatId AND trashedAt IS NULL
             AND (:showHidden = 1 OR isHidden = 0)
             AND (:showArchived = 1 OR isArchived = 0)"""
    )
    fun observeLinks(
        chatId: Long?,
        showHidden: Boolean,
        showArchived: Boolean
    ): Flow<List<FolderLink>>

    @Query("UPDATE folders SET chatId = :chatId WHERE chatId IS NULL")
    suspend fun claimUnownedRows(chatId: Long)

    @Query(
        """WITH RECURSIVE $ARCHIVED_TREE
           SELECT id FROM folders
            WHERE chatId IS :chatId AND id IN (SELECT id FROM archived_folders)"""
    )
    fun observeArchivedTreeIds(chatId: Long?): Flow<List<String>>

    @Query(
        """SELECT * FROM folders
           WHERE parentId IS :parentId AND chatId IS :chatId AND trashedAt IS NULL"""
    )
    suspend fun childrenOf(parentId: String?, chatId: Long?): List<FolderEntity>

    @Query(
        """WITH RECURSIVE covering_folders(id) AS (
               SELECT id FROM folders WHERE isFavorite = 1
               UNION
               SELECT folders.id FROM folders
               JOIN covering_folders ON folders.parentId = covering_folders.id
           ), $HIDDEN_TREE, $ARCHIVED_TREE
           SELECT folders.*,
                  (SELECT COUNT(*) FROM files
                    WHERE files.folderId = folders.id AND files.trashedAt IS NULL
                      AND files.isHidden = 0 AND files.isArchived = 0) AS fileCount,
                  (SELECT COUNT(*) FROM folders AS child
                    WHERE child.parentId = folders.id AND child.trashedAt IS NULL) AS folderCount
             FROM folders
            WHERE trashedAt IS NULL AND isFavorite = 1 AND chatId IS :chatId
              AND (parentId IS NULL OR parentId NOT IN (SELECT id FROM covering_folders))
              AND id NOT IN (SELECT id FROM hidden_folders)
              AND id NOT IN (SELECT id FROM archived_folders)
            ORDER BY name COLLATE NOCASE ASC"""
    )
    fun observeFavorites(chatId: Long?): Flow<List<FolderWithCount>>

    @Query(
        """WITH RECURSIVE covering_folders(id) AS (
               SELECT id FROM folders WHERE isAvailableOffline = 1
               UNION
               SELECT folders.id FROM folders
               JOIN covering_folders ON folders.parentId = covering_folders.id
           ), $HIDDEN_TREE, $ARCHIVED_TREE
           SELECT folders.*,
                  (SELECT COUNT(*) FROM files
                    WHERE files.folderId = folders.id AND files.trashedAt IS NULL
                      AND files.isHidden = 0 AND files.isArchived = 0) AS fileCount,
                  (SELECT COUNT(*) FROM folders AS child
                    WHERE child.parentId = folders.id AND child.trashedAt IS NULL) AS folderCount
             FROM folders
            WHERE trashedAt IS NULL AND isAvailableOffline = 1 AND chatId IS :chatId
              AND (parentId IS NULL OR parentId NOT IN (SELECT id FROM covering_folders))
              AND id NOT IN (SELECT id FROM hidden_folders)
              AND id NOT IN (SELECT id FROM archived_folders)
            ORDER BY name COLLATE NOCASE ASC"""
    )
    fun observeAvailableOffline(chatId: Long?): Flow<List<FolderWithCount>>

    @Query(
        """WITH RECURSIVE covering_folders(id) AS (
               SELECT id FROM folders WHERE isArchived = 1
               UNION
               SELECT folders.id FROM folders
               JOIN covering_folders ON folders.parentId = covering_folders.id
           ), $HIDDEN_TREE
           SELECT folders.*,
                  (SELECT COUNT(*) FROM files
                    WHERE files.folderId = folders.id AND files.trashedAt IS NULL) AS fileCount,
                  (SELECT COUNT(*) FROM folders AS child
                    WHERE child.parentId = folders.id AND child.trashedAt IS NULL) AS folderCount
             FROM folders
            WHERE trashedAt IS NULL AND isArchived = 1 AND chatId IS :chatId
              AND (parentId IS NULL OR parentId NOT IN (SELECT id FROM covering_folders))
              AND id NOT IN (SELECT id FROM hidden_folders)
            ORDER BY name COLLATE NOCASE ASC"""
    )
    fun observeArchived(chatId: Long?): Flow<List<FolderWithCount>>

    @Query(
        """WITH RECURSIVE covering_folders(id) AS (
               SELECT id FROM folders WHERE isHidden = 1
               UNION
               SELECT folders.id FROM folders
               JOIN covering_folders ON folders.parentId = covering_folders.id
           )
           SELECT folders.*,
                  (SELECT COUNT(*) FROM files
                    WHERE files.folderId = folders.id AND files.trashedAt IS NULL) AS fileCount,
                  (SELECT COUNT(*) FROM folders AS child
                    WHERE child.parentId = folders.id AND child.trashedAt IS NULL) AS folderCount
             FROM folders
            WHERE trashedAt IS NULL AND isHidden = 1 AND chatId IS :chatId
              AND (parentId IS NULL OR parentId NOT IN (SELECT id FROM covering_folders))
            ORDER BY name COLLATE NOCASE ASC"""
    )
    fun observeHidden(chatId: Long?): Flow<List<FolderWithCount>>

    @Query(
        """SELECT name FROM folders
           WHERE parentId IS :parentId AND chatId IS :chatId AND trashedAt IS NULL"""
    )
    suspend fun namesIn(parentId: String?, chatId: Long?): List<String>

    @Query(
        """SELECT name FROM folders
           WHERE parentId IS :parentId AND chatId IS :chatId
             AND trashedAt IS NULL AND id != :excludeId"""
    )
    suspend fun namesInExcluding(
        parentId: String?,
        chatId: Long?,
        excludeId: String
    ): List<String>

    @Query(
        "UPDATE folders SET name = :name, modifiedAt = :modifiedAt, changedAt = :modifiedAt WHERE id = :id"
    )
    suspend fun rename(id: String, name: String, modifiedAt: Long)

    @Query(
        """UPDATE folders SET parentId = :parentId, modifiedAt = :modifiedAt, changedAt = :modifiedAt
           WHERE id = :id"""
    )
    suspend fun move(id: String, parentId: String?, modifiedAt: Long)

    @Query("UPDATE folders SET isFavorite = :favorite, changedAt = :changedAt WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, changedAt: Long)

    @Query("UPDATE folders SET isAvailableOffline = :available WHERE id = :id")
    suspend fun setAvailableOffline(id: String, available: Boolean)

    @Query("UPDATE folders SET isHidden = :hidden, changedAt = :changedAt WHERE id = :id")
    suspend fun setHidden(id: String, hidden: Boolean, changedAt: Long)

    @Query("UPDATE folders SET isArchived = :archived, changedAt = :changedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, changedAt: Long)

    @Query("UPDATE folders SET icon = :icon, changedAt = :changedAt WHERE id = :id")
    suspend fun setIcon(id: String, icon: String?, changedAt: Long)

    @Query(
        """UPDATE folders SET trashedAt = :trashedAt, preTrashParentId = parentId, parentId = NULL,
                  changedAt = :trashedAt
           WHERE id = :id"""
    )
    suspend fun moveToTrash(id: String, trashedAt: Long)

    @Query(
        """UPDATE folders SET parentId = preTrashParentId, trashedAt = NULL, preTrashParentId = NULL,
                  changedAt = :changedAt
           WHERE id = :id"""
    )
    suspend fun restoreFromTrash(id: String, changedAt: Long)

    @Query(
        """SELECT * FROM folders
           WHERE trashedAt IS NOT NULL AND chatId IS :chatId
             AND (preTrashParentId IS NULL
                  OR preTrashParentId NOT IN
                     (SELECT id FROM folders WHERE trashedAt IS NOT NULL))
           ORDER BY trashedAt DESC"""
    )
    fun observeTrashRoots(chatId: Long?): Flow<List<FolderEntity>>

    @Query(
        """SELECT * FROM folders
           WHERE trashedAt IS NOT NULL AND preTrashParentId IN (:parentIds)
             AND chatId IS :chatId"""
    )
    suspend fun trashedChildrenOf(parentIds: List<String>, chatId: Long?): List<FolderEntity>

    @Query(
        """SELECT preTrashParentId AS parentId, COUNT(*) AS childCount FROM folders
           WHERE trashedAt IS NOT NULL AND preTrashParentId IN (:parentIds)
             AND chatId IS :chatId
           GROUP BY preTrashParentId"""
    )
    suspend fun trashedFolderCounts(parentIds: List<String>, chatId: Long?): List<TrashChildCount>

    @Query(
        """SELECT child.* FROM folders AS child
           JOIN folders AS parent ON child.parentId = parent.id
           WHERE child.trashedAt IS NULL AND parent.trashedAt IS NOT NULL
             AND child.chatId IS :chatId"""
    )
    suspend fun untrashedChildrenOfTrashed(chatId: Long?): List<FolderEntity>

    @Query(
        """SELECT * FROM folders WHERE trashedAt IS NOT NULL AND trashedAt < :threshold
             AND (chatId IS NULL OR chatId NOT IN
                 (SELECT chatId FROM storage_channels WHERE access != 'OWNER'))"""
    )
    suspend fun trashOlderThan(threshold: Long): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE trashedAt IS NOT NULL AND chatId IS :chatId")
    suspend fun trashInChat(chatId: Long?): List<FolderEntity>

    @Query("SELECT COUNT(*) FROM folders WHERE parentId = :id OR preTrashParentId = :id")
    suspend fun childCount(id: String): Int

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM folders WHERE chatId IS :chatId")
    suspend fun allFolders(chatId: Long?): List<FolderEntity>

    @Query("SELECT * FROM folders")
    suspend fun allFoldersAnyOwner(): List<FolderEntity>

    @Query("UPDATE folders SET chatId = :chatId WHERE id = :id")
    suspend fun setChatId(id: String, chatId: Long?)
}
