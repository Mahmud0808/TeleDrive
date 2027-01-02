package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.RemoteDocumentPage
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.core.telegram.resolveStorageChat
import com.drdisagree.teledrive.data.local.dao.CaptionOverrideDao
import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.dao.FolderTombstoneDao
import com.drdisagree.teledrive.data.local.entity.CaptionOverrideEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.data.local.entity.FolderTombstoneEntity
import com.drdisagree.teledrive.data.remote.telegram.ExtraFields
import com.drdisagree.teledrive.data.remote.telegram.FolderStateCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteCaptionOverride
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderEntry
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderState
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderTombstone
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * File captions only carry a folder path, so this document keeps empty folders, ids and flags
 * across a wipe.
 */
class FolderStateSynchronizer(
    private val storagePaths: AppStoragePaths,
    private val telegramClient: TelegramClient,
    private val folderDao: FolderDao,
    private val tombstoneDao: FolderTombstoneDao,
    private val settingsRepository: SettingsRepository,
    private val streamCrypto: StreamCrypto,
    private val driveKeys: DriveKeys,
    private val folderMerger: FolderMerger,
    private val captionOverrideDao: CaptionOverrideDao
) {

    private val mutex = Mutex()

    @Volatile
    var indexMessageId: Long? = null
        private set

    /**
     * A document unreadable without the content key is replaced, since waiting for that key would
     * block every folder change.
     */
    suspend fun push() = mutex.withLock { publish(pointIndexAt = null) }

    suspend fun pointIndexAt(messageId: Long) = mutex.withLock { publish(pointIndexAt = messageId) }

    suspend fun canPublish(): Boolean =
        canPublish(settingsRepository.preferences.first().storageChatId)

    fun canPublish(chatId: Long?): Boolean = driveKeys.canEdit(chatId)

    private suspend fun publish(pointIndexAt: Long?) {
        val chatId = storageChatId()
        if (!driveKeys.canEdit(chatId)) return

        val existing = findStateDocuments(chatId)
        var remote: RemoteFolderState? = null

        for (document in existing) {
            when (val read = read(document, chatId)) {
                is RemoteFolderRead.Ok -> remote = combined(remote, read.state)
                RemoteFolderRead.Unreadable -> {
                    check(!driveKeys.access.isGuest(chatId)) { "Folder state of a shared drive is unreadable" }
                    SafeLog.w(TAG, "Folder state unreadable, replacing it")
                }
                RemoteFolderRead.Unavailable -> error("Folder state download failed")
            }
        }

        val localOverrides = captionOverrideDao.inChat(chatId)
        val overrides = CaptionOverrideMerge.merge(
            localOverrides.map { it.toRemote() },
            remote?.captionOverrides.orEmpty()
        ).filter { it.caption.isNotEmpty() || it.clock >= deletionCutoff() }

        val state = merged(chatId, remote).copy(
            indexMessageId = pointIndexAt ?: remote?.indexMessageId,
            captionOverrides = overrides,
            extra = remote?.extra.orEmpty()
        )

        applyLocally(chatId, state)
        applyOverrides(chatId, overrides, localOverrides)

        val staging = File(storagePaths.cacheDir, RemoteFolderState.FILE_NAME)
        val payload = FolderStateCodec.encode(state).toByteArray(Charsets.UTF_8)
        val sealed = if (driveKeys.shouldEncrypt(chatId)) {
            seal(payload, chatId) ?: return
        } else {
            payload
        }

        staging.writeBytes(sealed)

        try {
            telegramClient.uploadDocument(
                chatId = chatId,
                localPath = staging.absolutePath,
                fileName = RemoteFolderState.FILE_NAME,
                mimeType = "application/json",
                caption = RemoteFolderState.MARKER
            ).collect { event ->
                if (event is TelegramUploadEvent.Completed) Unit
            }

            overrides.forEach { captionOverrideDao.clearPendingPublish(chatId, it.messageId, it.clock) }

            if (existing.isNotEmpty()) {
                telegramClient.deleteMessages(chatId, existing.map { it.messageId })
            }
        } finally {
            staging.delete()
        }

        tombstoneDao.deleteOlderThan(deletionCutoff())
        captionOverrideDao.deleteRemovalsOlderThan(chatId, deletionCutoff())
        indexMessageId = state.indexMessageId
    }

    /**
     * Sealed with the content key when encryption is on; older plaintext documents stay readable by
     * the magic header.
     */
    private fun seal(payload: ByteArray, chatId: Long): ByteArray? {
        val key = driveKeys.get(chatId) ?: return null
        return MAGIC + streamCrypto.encryptBytes(key, payload)
    }

    private fun unseal(blob: ByteArray, chatId: Long): String? {
        if (!blob.copyOfRange(0, minOf(MAGIC.size, blob.size)).contentEquals(MAGIC)) {
            return String(blob, Charsets.UTF_8)
        }

        val sealed = blob.copyOfRange(MAGIC.size, blob.size)
        return listOfNotNull(driveKeys.ownKey(chatId), driveKeys.sharedKey(chatId))
            .firstNotNullOfOrNull { key ->
                runCatching { String(streamCrypto.decryptBytes(key, sealed), Charsets.UTF_8) }
                    .getOrNull()
            }
    }

    /** Never publishes, so applying other devices' changes cannot echo back. */
    suspend fun pull(): FolderStatePull = mutex.withLock {
        val chatId = storageChatId()
        var remote: RemoteFolderState? = null

        for (document in findStateDocuments(chatId)) {
            val read = read(document, chatId) as? RemoteFolderRead.Ok ?: continue
            remote = combined(remote, read.state)
        }

        val found = remote ?: return@withLock FolderStatePull()

        val localOverrides = captionOverrideDao.inChat(chatId)
        val changedOverrides = applyOverrides(
            chatId,
            CaptionOverrideMerge.merge(localOverrides.map { it.toRemote() }, found.captionOverrides),
            localOverrides
        )

        if (driveKeys.canEdit(chatId) && folderDao.pendingPublishCount(chatId) > 0) {
            return@withLock FolderStatePull(changedOverrides = changedOverrides)
        }

        indexMessageId = found.indexMessageId
        FolderStatePull(applyLocally(chatId, merged(chatId, found)), changedOverrides)
    }

    suspend fun hasPendingOverrides(): Boolean {
        val chatId = settingsRepository.preferences.first().storageChatId ?: return false
        return driveKeys.canEdit(chatId) && captionOverrideDao.pendingCount(chatId) > 0
    }

    private suspend fun applyOverrides(
        chatId: Long,
        merged: List<RemoteCaptionOverride>,
        local: List<CaptionOverrideEntity>
    ): Set<Long> {
        val byMessage = local.associateBy { it.messageId }

        return merged.mapNotNullTo(mutableSetOf()) { entry ->
            val current = byMessage[entry.messageId]
            val applied = when {
                current == null -> captionOverrideDao.insertIfAbsent(
                    CaptionOverrideEntity(chatId, entry.messageId, entry.caption, entry.clock)
                ) != -1L

                current.clock < entry.clock ||
                        (current.clock == entry.clock && current.caption != entry.caption) ->
                    captionOverrideDao.replaceIfUnchanged(
                        chatId, entry.messageId, entry.caption, entry.clock, false, current.clock, current.caption
                    ) > 0

                else -> false
            }

            entry.messageId.takeIf { applied }
        }
    }

    private fun CaptionOverrideEntity.toRemote() = RemoteCaptionOverride(messageId, caption, clock)

    private suspend fun read(document: RemoteDocument, chatId: Long): RemoteFolderRead {
        var localPath: String? = null
        telegramClient.downloadDocument(document.remoteFileId).collect { event ->
            if (event is TelegramDownloadEvent.Completed) localPath = event.localPath
        }

        val blob = localPath?.let(::File)?.takeIf { it.exists() }?.readBytes()
            ?: return RemoteFolderRead.Unavailable
        val payload = unseal(blob, chatId) ?: return RemoteFolderRead.Unreadable

        return runCatching { FolderStateCodec.decode(payload) }
            .fold({ RemoteFolderRead.Ok(it) }, { RemoteFolderRead.Unreadable })
    }

    private fun combined(first: RemoteFolderState?, next: RemoteFolderState): RemoteFolderState =
        if (first == null) {
            next
        } else {
            FolderStateMerge.merge(
                local = first.folders,
                localDeleted = first.deleted,
                remote = next,
                keepDeletionsSince = deletionCutoff()
            ).copy(
                indexMessageId = listOfNotNull(first.indexMessageId, next.indexMessageId).maxOrNull(),
                captionOverrides = CaptionOverrideMerge.merge(first.captionOverrides, next.captionOverrides),
                extra = next.extra + first.extra
            )
        }

    private suspend fun merged(chatId: Long, remote: RemoteFolderState?): RemoteFolderState =
        FolderStateMerge.merge(
            local = folderDao.allFolders(chatId).map { it.toEntry() },
            localDeleted = tombstoneDao.inChat(chatId).map {
                RemoteFolderTombstone(it.id, it.deletedAt, it.mergedInto)
            },
            remote = remote,
            keepDeletionsSince = deletionCutoff()
        )

    /**
     * Updates instead of REPLACE: REPLACE deletes the row first, and the foreign keys would take
     * its subfolders with it.
     */
    private suspend fun applyLocally(chatId: Long, state: RemoteFolderState): Int {
        var changed = 0

        for (entry in state.folders.sortedBy { depthOf(it, state.folders) }) {
            val existing = folderDao.byId(entry.id)
            if (existing?.chatId != null && existing.chatId != chatId) continue
            if (existing != null && existing.changedAt >= entry.clock &&
                existing.parentId == entry.parentId
            ) continue

            if (existing != null && existing.changedAt >= entry.clock) {
                folderDao.update(existing.copy(parentId = entry.parentId))
                changed++
                continue
            }

            val row = FolderEntity(
                id = entry.id,
                chatId = chatId,
                parentId = entry.parentId,
                name = entry.name,
                isHidden = entry.hidden,
                isArchived = entry.archived,
                isFavorite = entry.favorite,
                isAvailableOffline = existing?.isAvailableOffline == true,
                icon = entry.icon,
                trashedAt = entry.trashedAt,
                preTrashParentId = entry.preTrashParentId,
                pendingPublish = existing?.pendingPublish == true,
                createdAt = entry.createdAt,
                modifiedAt = entry.modifiedAt,
                changedAt = entry.clock,
                extra = ExtraFields.toText(entry.extra)
            )

            if (existing == null) {
                folderDao.upsert(row)
                SafeLog.d(TAG, "Folder state added folder ${entry.id}")
            } else {
                folderDao.update(row)
            }

            changed++
        }

        val keep = state.deleted.mapTo(mutableSetOf()) { it.id }
        tombstoneDao.inChat(chatId).map { it.id }.filterNot { it in keep }
            .chunked(SQL_BATCH)
            .forEach { tombstoneDao.delete(chatId, it) }

        val pending = tombstoneDao.pendingIds().toSet()
        tombstoneDao.upsert(
            state.deleted.map {
                FolderTombstoneEntity(it.id, chatId, it.deletedAt, it.mergedInto, pendingPublish = it.id in pending)
            }
        )

        changed += folderMerger.mergeDuplicates(chatId)

        val all = folderDao.allFolders(chatId)
        val survivors = state.deleted.mapNotNull { deletion -> deletion.mergedInto?.let { deletion.id to it } }.toMap()
        val deletedIds = state.deleted.mapTo(mutableSetOf()) { it.id }

        for (deletion in state.deleted) {
            val folder = all.firstOrNull { it.id == deletion.id } ?: continue
            if (folder.changedAt > deletion.deletedAt ||
                hasNewerDescendant(folder.id, deletion.deletedAt, all)
            ) {
                SafeLog.d(TAG, "Kept deleted folder ${folder.id}: it changed after the deletion")
                continue
            }

            survivorIn(folder.id, survivors, deletedIds, all)?.let { survivor ->
                folderMerger.moveContents(folder.id, survivor)
                SafeLog.d(TAG, "Moved the contents of merged folder ${folder.id} into $survivor")
            }

            folderDao.delete(folder.id)
            changed++
        }

        return changed
    }

    private fun survivorIn(
        folderId: String,
        survivors: Map<String, String>,
        deletedIds: Set<String>,
        all: List<FolderEntity>
    ): String? {
        var current = survivors[folderId] ?: return null
        repeat(MAX_DEPTH) {
            if (current !in deletedIds && all.any { it.id == current }) return current
            current = survivors[current] ?: return null
        }

        return null
    }

    private fun hasNewerDescendant(
        folderId: String,
        deletedAt: Long,
        all: List<FolderEntity>
    ): Boolean {
        var frontier = listOf(folderId)
        var guard = 0

        while (frontier.isNotEmpty() && guard++ < MAX_DEPTH) {
            val children = all.filter { it.parentId in frontier || it.preTrashParentId in frontier }
            if (children.any { it.changedAt > deletedAt }) return true
            frontier = children.map { it.id }
        }

        return false
    }

    private fun deletionCutoff(): Long = System.currentTimeMillis() - DELETION_RETENTION_MS

    private fun FolderEntity.toEntry() = RemoteFolderEntry(
        id = id,
        parentId = parentId,
        name = name,
        hidden = isHidden,
        archived = isArchived,
        favorite = isFavorite,
        icon = icon,
        trashedAt = trashedAt,
        preTrashParentId = preTrashParentId,
        createdAt = createdAt,
        modifiedAt = modifiedAt,
        changedAt = changedAt,
        extra = ExtraFields.fromText(extra)
    )

    private fun depthOf(
        entry: RemoteFolderEntry,
        all: List<RemoteFolderEntry>
    ): Int {
        var depth = 0
        var parentId = entry.parentId
        var guard = 0

        while (parentId != null && guard++ < MAX_DEPTH) {
            depth++
            parentId = all.firstOrNull { it.id == parentId }?.parentId
        }

        return depth
    }

    private suspend fun findStateDocuments(chatId: Long): List<RemoteDocument> {
        val found = mutableListOf<RemoteDocument>()
        var fromMessageId = 0L
        var pages = 0
        var pagesAfterFirst = 0

        while (pages++ < MAX_PAGES) {
            val page = try {
                telegramClient.fetchDocuments(chatId, fromMessageId, PAGE_SIZE)
            } catch (e: TelegramException) {
                SafeLog.w(TAG, "Folder state lookup failed: ${e.code}")
                break
            }

            found += page.documents.filter(::isFolderState)

            if (found.isEmpty() && fromMessageId == 0L) {
                found += taggedStates(chatId, page)
                if (found.isNotEmpty()) break
            }

            if (found.isNotEmpty() && pagesAfterFirst++ >= EXTRA_PAGES) break
            if (page.nextFromMessageId == 0L) break
            fromMessageId = page.nextFromMessageId
        }

        val newest = found.maxByOrNull { it.messageId } ?: return emptyList()
        return found
            .filter { newest.dateSeconds - it.dateSeconds <= SAME_BURST_SECONDS }
            .sortedByDescending { it.messageId }
    }

    private suspend fun taggedStates(
        chatId: Long,
        firstPage: RemoteDocumentPage
    ): List<RemoteDocument> {
        if (firstPage.nextFromMessageId == 0L) return emptyList()

        return telegramClient.findTagged(
            chatId,
            RemoteFolderState.MARKER,
            RemoteFolderState.FILE_NAME,
            ::isFolderState
        ).orEmpty()
    }

    private fun isFolderState(document: RemoteDocument): Boolean =
        document.fileName == RemoteFolderState.FILE_NAME ||
                document.caption.startsWith(RemoteFolderState.MARKER)

    private suspend fun storageChatId(): Long {
        val prefs = settingsRepository.preferences.first()
        val chatId = telegramClient.resolveStorageChat(prefs.storageChatId, driveKeys.access)
        if (chatId != prefs.storageChatId) {
            settingsRepository.update { it.copy(storageChatId = chatId) }
        }

        return chatId
    }

    companion object {
        private const val TAG = "FolderStateSync"
        private val MAGIC = byteArrayOf(0x54, 0x44, 0x46, 0x53) // "TDFS"
        private const val PAGE_SIZE = 100
        private const val SQL_BATCH = 500
        private const val MAX_PAGES = 200
        private const val MAX_DEPTH = 64
        private const val EXTRA_PAGES = 1
        private const val SAME_BURST_SECONDS = 600
        private const val DELETION_RETENTION_MS = 180L * 24 * 60 * 60 * 1000
    }
}
