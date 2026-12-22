package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.MergedFolders
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.dao.FolderTombstoneDao
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.data.local.database.inImmediateTransaction
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.data.local.entity.FolderTombstoneEntity

class FolderMerger(
    private val folderDao: FolderDao,
    private val fileDao: FileDao,
    private val tombstoneDao: FolderTombstoneDao,
    private val database: TeleDriveDatabase,
    private val mergedFolders: MergedFolders
) {

    suspend fun mergeDuplicates(chatId: Long): Int {
        val merged = database.inImmediateTransaction { mergeAll(chatId) }
        if (merged > 0) SafeLog.d(TAG, "Merged $merged duplicate folders")
        return merged
    }

    suspend fun moveContents(fromId: String, toId: String) {
        database.inImmediateTransaction {
            val now = System.currentTimeMillis()
            fileDao.moveAllBetweenFolders(fromId, toId)
            fileDao.retargetTrashedBetweenFolders(fromId, toId)
            folderDao.reparentChildren(fromId, toId, now)
            folderDao.retargetTrashedChildren(fromId, toId, now)
        }

        mergedFolders.record(fromId, toId)
    }

    private suspend fun mergeAll(chatId: Long): Int {
        var merged = 0

        repeat(MAX_PASSES) {
            val groups = folderDao.allFolders(chatId)
                .filter { it.trashedAt == null }
                .groupBy { it.parentId to it.name.lowercase() }
                .values
                .filter { it.size > 1 }
            if (groups.isEmpty()) return merged

            val now = System.currentTimeMillis()
            for (group in groups) {
                val ordered = group.sortedWith(compareBy<FolderEntity>({ it.createdAt }, { it.id }))
                val survivor = ordered.first()

                ordered.drop(1).forEach { loser ->
                    fileDao.moveAllBetweenFolders(loser.id, survivor.id)
                    fileDao.retargetTrashedBetweenFolders(loser.id, survivor.id)
                    folderDao.reparentChildren(loser.id, survivor.id, now)
                    folderDao.retargetTrashedChildren(loser.id, survivor.id, now)

                    tombstoneDao.upsert(
                        listOf(
                            FolderTombstoneEntity(
                                id = loser.id,
                                chatId = chatId,
                                deletedAt = now,
                                mergedInto = survivor.id,
                                pendingPublish = true
                            )
                        )
                    )

                    folderDao.delete(loser.id)
                    mergedFolders.record(loser.id, survivor.id)
                    merged++
                }
            }

            folderDao.markPendingPublish()
        }

        return merged
    }

    private companion object {
        const val TAG = "FolderMerger"
        const val MAX_PASSES = 64
    }
}
