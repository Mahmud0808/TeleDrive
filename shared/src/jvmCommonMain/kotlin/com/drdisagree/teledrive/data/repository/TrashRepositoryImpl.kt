package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.SecureFileDeleter
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.transfer.PreviewUploader
import com.drdisagree.teledrive.data.local.NameSortKey
import com.drdisagree.teledrive.data.local.dao.BackupDao
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.dao.FolderTombstoneDao
import com.drdisagree.teledrive.data.local.dao.PendingDeleteDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderTombstoneEntity
import com.drdisagree.teledrive.data.local.entity.PendingDeleteEntity
import com.drdisagree.teledrive.data.mapper.toDomain
import com.drdisagree.teledrive.domain.model.TrashItem
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
class TrashRepositoryImpl(
    private val storagePaths: AppStoragePaths,
    private val fileDao: FileDao,
    private val folderDao: FolderDao,
    private val backupDao: BackupDao,
    private val thumbnailDao: ThumbnailDao,
    private val telegramClient: TelegramClient,
    private val secureFileDeleter: SecureFileDeleter,
    private val publishScheduler: PublishScheduler,
    private val pendingDeleteDao: PendingDeleteDao,
    private val filePartDao: FilePartDao,
    private val activeChannel: ActiveChannel,
    private val transferRepository: TransferRepository,
    private val tombstoneDao: FolderTombstoneDao
) : TrashRepository {

    override fun observeTrash(): Flow<List<TrashItem>> =
        activeChannel.observe().flatMapLatest { chatId ->
            combine(
                fileDao.observeTrashRoots(chatId),
                folderDao.observeTrashRoots(chatId)
            ) { files, folders ->
                (files.map { TrashItem.File(it.toDomain()) } +
                        folders.map { TrashItem.Folder(it.toDomain()) })
                    .sortedByDescending { it.trashedAt }
            }
        }

    override suspend fun trashedChildCounts(folderIds: List<String>): Map<String, Int> {
        if (folderIds.isEmpty()) return emptyMap()

        val counts = mutableMapOf<String, Int>()
        val chatId = activeChannel.id()

        for (batch in folderIds.chunked(SQL_BATCH)) {
            for (row in folderDao.trashedFolderCounts(batch, chatId)) {
                counts[row.parentId] = (counts[row.parentId] ?: 0) + row.childCount
            }

            for (row in fileDao.trashedFileCounts(batch, chatId)) {
                counts[row.parentId] = (counts[row.parentId] ?: 0) + row.childCount
            }
        }

        return counts
    }

    override suspend fun trashedChildren(folderId: String): List<TrashItem> {
        val chatId = activeChannel.id()
        val folders = folderDao.trashedChildrenOf(listOf(folderId), chatId)
            .map { TrashItem.Folder(it.toDomain()) }
            .sortedBy { it.name.lowercase() }

        val files = fileDao.trashedInFolders(listOf(folderId), chatId)
            .map { TrashItem.File(it.toDomain()) }
            .sortedBy { it.name.lowercase() }

        return folders + files
    }

    override suspend fun moveFilesToTrash(ids: List<String>): AppResult<Unit> {
        val trashedAt = System.currentTimeMillis()
        ids.chunked(SQL_BATCH).forEach { fileDao.moveToTrash(it, trashedAt) }
        markFilesDirty(ids)
        return AppResult.Success(Unit)
    }

    override suspend fun moveFolderToTrash(id: String): AppResult<Unit> {
        val descendants = collectDescendantFolderIds(id)
        val chatId = activeChannel.id()
        val fileIds = descendants.flatMap { fileDao.filesInFolder(it, chatId) }.map { it.id }
        val trashedAt = System.currentTimeMillis()

        fileIds.chunked(SQL_BATCH).forEach { fileDao.moveToTrash(it, trashedAt) }
        descendants.reversed().forEach { folderDao.moveToTrash(it, trashedAt) }
        markFolderStateDirty()

        return AppResult.Success(Unit)
    }

    private suspend fun markFilesDirty(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(SQL_BATCH).forEach { fileDao.markPendingPublish(it) }
        publishScheduler.kick()
    }

    private suspend fun markFolderStateDirty() {
        folderDao.markPendingPublish()
        publishScheduler.kick()
    }

    override suspend fun repairTrashTree() {
        var repaired: Int
        var guard = 0

        do {
            val orphans = folderDao.untrashedChildrenOfTrashed(activeChannel.id())
            val trashedAt = System.currentTimeMillis()
            orphans.forEach { folder -> folderDao.moveToTrash(folder.id, trashedAt) }
            repaired = orphans.size
        } while (repaired > 0 && guard++ < MAX_FOLDER_DEPTH)
    }

    override suspend fun restoreFiles(ids: List<String>): AppResult<Unit> {
        if (ids.isEmpty()) return AppResult.Success(Unit)

        val entities = ids.chunked(SQL_BATCH).flatMap { fileDao.byIds(it) }
        entities.mapNotNull { it.preTrashFolderId }.distinct().forEach { restoreAncestors(it) }

        val orphaned = entities.filter { entity ->
            val parent = entity.preTrashFolderId
            parent != null && folderDao.byId(parent) == null
        }

        ids.chunked(SQL_BATCH).forEach { fileDao.restoreFromTrash(it) }

        if (orphaned.isNotEmpty()) {
            val now = System.currentTimeMillis()
            orphaned.map { it.id }.chunked(SQL_BATCH).forEach { fileDao.move(it, null, now) }
        }

        renameClashes(ids)
        markFolderStateDirty()
        markFilesDirty(ids)

        return AppResult.Success(Unit)
    }

    private suspend fun renameClashes(ids: List<String>) {
        val now = System.currentTimeMillis()

        ids.chunked(SQL_BATCH).flatMap { fileDao.byIds(it) }.forEach { restored ->
            val free = fileDao.freeNameIn(restored.folderId, restored.name, restored.id)
            if (free != restored.name) fileDao.rename(restored.id, free, NameSortKey.of(free), now)
        }
    }

    override suspend fun restoreFolder(id: String): AppResult<Unit> {
        val folderIds = collectTrashedDescendantFolderIds(id)
        val fileIds = trashedFileIdsIn(folderIds, activeChannel.id())
        val restoredAt = System.currentTimeMillis()

        folderIds.reversed().forEach { folderDao.restoreFromTrash(it, restoredAt) }
        restoreAncestors(folderDao.byId(id)?.parentId)

        val restoredParent = folderDao.byId(id)?.parentId
        if (restoredParent != null && folderDao.byId(restoredParent) == null) {
            folderDao.move(id, null, System.currentTimeMillis())
        }

        fileIds.chunked(SQL_BATCH).forEach { fileDao.restoreFromTrash(it) }
        markFolderStateDirty()
        markFilesDirty(fileIds)

        return AppResult.Success(Unit)
    }

    private suspend fun iconsKeptElsewhere(entities: List<FileEntity>): Set<String> {
        val deleting = entities.mapNotNull { it.iconFileId }.groupingBy { it }.eachCount()
        if (deleting.isEmpty()) return emptySet()

        val total = deleting.keys.toList().chunked(SQL_BATCH)
            .flatMap { fileDao.iconReferences(it) }
            .groupingBy { it }.eachCount()

        return deleting.filter { (icon, count) -> (total[icon] ?: 0) > count }.keys
    }

    override suspend fun deleteFilesPermanently(ids: List<String>): AppResult<Unit> {
        if (ids.isEmpty()) return AppResult.Success(Unit)

        transferRepository.cancelForFiles(ids)
        val entities = ids.chunked(SQL_BATCH).flatMap { fileDao.byIds(it) }

        val parts = ids.chunked(SQL_BATCH).flatMap { filePartDao.partsOfAll(it) }
        val sharedIcons = iconsKeptElsewhere(entities)
        val remoteByChat = (
                entities
                    .filter { it.chatId != null && it.messageId != null }
                    .map { it.chatId!! to it.messageId!! } +
                        parts
                            .filter { it.chatId != null && it.messageId != null }
                            .map { it.chatId!! to it.messageId!! } +
                        entities
                            .filter { it.chatId != null && it.iconFileId != null }
                            .filter { it.iconFileId !in sharedIcons }
                            .mapNotNull { entity ->
                                val iconMsgId = entity.iconFileId?.let(PreviewUploader::messageIdOf)
                                if (iconMsgId != null) entity.chatId!! to iconMsgId else null
                            }
                )
            .distinct()
            .groupBy({ it.first }, { it.second })

        pendingDeleteDao.upsertAll(
            remoteByChat.flatMap { (chatId, messageIds) ->
                messageIds.map { messageId ->
                    PendingDeleteEntity(chatId, messageId, ids.first())
                }
            }
        )

        for ((chatId, messageIds) in remoteByChat) {
            try {
                telegramClient.deleteMessages(chatId, messageIds)
                SafeLog.d(TAG, "Deleted ${messageIds.size} messages from storage chat")
            } catch (e: TelegramException) {
                SafeLog.w(TAG, "Deleting ${messageIds.size} messages failed", e)
                publishScheduler.kick()
                return AppResult.Failure(
                    if (e.isRateLimit) AppError.RateLimited(e.retryAfterSeconds ?: 0)
                    else AppError.TelegramError(e.code, e.message)
                )
            }
        }

        if (remoteByChat.isEmpty()) {
            SafeLog.d(TAG, "No remote copies to delete for ${entities.size} files")
        }

        for (entity in entities) {
            thumbnailDao.byFileId(entity.id)?.let { thumb ->
                secureFileDeleter.delete(File(thumb.path))
                thumbnailDao.delete(entity.id)
            }

            entity.localPath?.let { path -> deleteStagedCopy(File(path)) }
        }

        ids.chunked(SQL_BATCH).forEach { chunk ->
            backupDao.deleteRecordsForFiles(chunk)
            filePartDao.deleteFor(chunk)
            fileDao.deleteByIds(chunk)
        }

        for ((chatId, messageIds) in remoteByChat) {
            pendingDeleteDao.clear(chatId, messageIds)
        }

        return AppResult.Success(Unit)
    }

    override suspend fun deleteFolderPermanently(id: String): AppResult<Unit> {
        val folderIds = collectTrashedDescendantFolderIds(id)
        val chatId = activeChannel.id()
        val fileIds = trashedFileIdsIn(folderIds, chatId)
        val result = deleteFilesPermanently(fileIds)
        if (result is AppResult.Failure) return result

        recordDeleted(folderIds.map { it to chatId })
        folderIds.reversed().forEach { folderDao.delete(it) }
        markFolderStateDirty()

        return AppResult.Success(Unit)
    }

    private suspend fun recordDeleted(folders: List<Pair<String, Long?>>) {
        if (folders.isEmpty()) return

        val deletedAt = System.currentTimeMillis()
        tombstoneDao.upsert(
            folders.map { (id, chatId) -> FolderTombstoneEntity(id, chatId, deletedAt, pendingPublish = true) }
        )
    }

    /** Only staging copies the app made are removed; the user's own files are never touched. */
    private fun deleteStagedCopy(file: File) {
        val staging = File(storagePaths.filesDir, IMPORT_DIR)
        if (!file.absolutePath.startsWith(staging.absolutePath + File.separator)) return
        secureFileDeleter.delete(file)
    }

    override suspend fun emptyTrash(): AppResult<Unit> {
        val chatId = activeChannel.id()
        val files = fileDao.trashInChat(chatId)
        SafeLog.d(TAG, "Emptying trash: ${files.size} files")

        var failure: AppResult.Failure? = null
        for (chunk in files.chunked(REMOTE_DELETE_BATCH)) {
            val result = deleteFilesPermanently(chunk.map { it.id })
            if (result is AppResult.Failure) failure = result
        }

        if (failure != null) return failure

        val folders = folderDao.trashInChat(chatId)
        recordDeleted(folders.map { it.id to it.chatId })
        folders.forEach { folderDao.delete(it.id) }
        if (folders.isNotEmpty()) markFolderStateDirty()

        return AppResult.Success(Unit)
    }

    override suspend fun clearExpired(days: Int): AppResult<Int> {
        if (days <= 0) return AppResult.Success(0)

        val threshold = System.currentTimeMillis() - days * MILLIS_PER_DAY
        val files = fileDao.trashOlderThan(threshold)
        val result = deleteFilesPermanently(files.map { it.id })
        if (result is AppResult.Failure) return result

        val folders = folderDao.trashOlderThan(threshold)
        recordDeleted(folders.map { it.id to it.chatId })
        folders.forEach { folderDao.delete(it.id) }
        if (folders.isNotEmpty()) markFolderStateDirty()

        return AppResult.Success(files.size + folders.size)
    }

    /** A folder whose parent row is gone for good falls back to the drive root. */
    private suspend fun restoreAncestors(folderId: String?) {
        var cursor = folderId
        var guard = 0

        while (cursor != null && guard++ < MAX_FOLDER_DEPTH) {
            val folder = folderDao.byId(cursor) ?: return
            if (folder.trashedAt == null) return

            val parentId = folder.preTrashParentId
            folderDao.restoreFromTrash(cursor, System.currentTimeMillis())

            if (parentId != null && folderDao.byId(parentId) == null) {
                folderDao.move(cursor, null, System.currentTimeMillis())
                return
            }

            cursor = parentId
        }
    }

    private suspend fun collectTrashedDescendantFolderIds(rootId: String): List<String> {
        val result = mutableListOf(rootId)
        var frontier = listOf(rootId)
        var guard = 0
        val chatId = activeChannel.id()

        while (frontier.isNotEmpty() && guard++ < MAX_FOLDER_DEPTH) {
            frontier = frontier.chunked(SQL_BATCH)
                .flatMap { folderDao.trashedChildrenOf(it, chatId) }
                .map { it.id }
            result.addAll(frontier)
        }

        return result
    }

    private suspend fun trashedFileIdsIn(folderIds: List<String>, chatId: Long?): List<String> =
        folderIds.chunked(SQL_BATCH).flatMap { fileDao.trashedInFolders(it, chatId) }.map { it.id }

    private suspend fun collectDescendantFolderIds(rootId: String): List<String> {
        val result = mutableListOf(rootId)
        var frontier = listOf(rootId)
        var guard = 0

        while (frontier.isNotEmpty() && guard++ < MAX_FOLDER_DEPTH) {
            frontier = frontier.flatMap { parent ->
                folderDao.childrenOf(parent, activeChannel.id()).map { it.id }
            }
            result.addAll(frontier)
        }

        return result
    }

    companion object {
        private const val TAG = "TrashRepository"
        private const val REMOTE_DELETE_BATCH = 100
        private const val IMPORT_DIR = "imports"
        private const val SQL_BATCH = 500
        private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000
        private const val MAX_FOLDER_DEPTH = 64
    }
}
