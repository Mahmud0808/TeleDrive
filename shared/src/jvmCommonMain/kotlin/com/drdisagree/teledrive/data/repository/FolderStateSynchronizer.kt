package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DriveFolderMapper
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.dao.FolderTombstoneDao
import com.drdisagree.teledrive.data.local.dao.IgnoreDao
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.data.local.entity.FolderTombstoneEntity
import com.drdisagree.teledrive.data.local.entity.IgnoredFileEntity
import com.drdisagree.teledrive.data.remote.telegram.ExtraFields
import com.drdisagree.teledrive.data.remote.telegram.FolderStateCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderEntry
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderState
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderTombstone
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Base64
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
    private val ignoreDao: IgnoreDao,
    private val settingsRepository: SettingsRepository,
    private val streamCrypto: StreamCrypto,
    private val wrappedKeyRepository: WrappedKeyRepository,
    private val folderMerger: FolderMerger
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

    private suspend fun publish(pointIndexAt: Long?) {
        val chatId = storageChatId()
        val existing = findStateDocuments(chatId)
        var remote: RemoteFolderState? = null
        val remoteIgnored = mutableListOf<RemoteIgnoreList>()
        for (document in existing) {
            when (val read = read(document)) {
                is RemoteFolderRead.Ok -> {
                    remote = combined(remote, read.state)
                    remoteIgnored += ignoreListIn(read.state.extra)
                }
                RemoteFolderRead.Unreadable -> SafeLog.w(TAG, "Folder state unreadable, replacing it")
                RemoteFolderRead.Unavailable -> error("Folder state download failed")
            }
        }
        // Other devices' ignores are folded in first, so this upload never drops them.
        mergeIgnored(chatId, remoteIgnored)
        val prefs = settingsRepository.preferences.first()
        val ignoreSnapshot = ignoreDao.everything(chatId)
        val state = merged(chatId, remote).copy(
            indexMessageId = pointIndexAt ?: remote?.indexMessageId,
            extra = withIgnoreList(remote?.extra.orEmpty(), ignoreSnapshot, prefs)
        )
        applyLocally(chatId, state)

        val staging = File(storagePaths.cacheDir, RemoteFolderState.FILE_NAME)
        val payload = FolderStateCodec.encode(state).toByteArray(Charsets.UTF_8)
        staging.writeBytes(
            if (prefs.encryptFiles && prefs.keyBackupCreated) seal(payload) else payload
        )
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
            if (existing.isNotEmpty()) {
                telegramClient.deleteMessages(chatId, existing.map { it.messageId })
            }
        } finally {
            staging.delete()
        }
        tombstoneDao.deleteOlderThan(deletionCutoff())
        ignoreSnapshot.maxOfOrNull { it.updatedAt }?.let { ignoreDao.clearPending(chatId, it) }
        ignoreDao.pruneRemoved(chatId, deletionCutoff())
        indexMessageId = state.indexMessageId
    }

    /** True while an ignore or un-ignore has not reached the channel yet. */
    suspend fun hasPendingIgnoreChanges(): Boolean =
        runCatching { ignoreDao.pendingCount(settingsRepository.preferences.first().storageChatId) > 0 }
            .getOrDefault(false)

    /**
     * Brings in ignores made on other devices without touching folders, so a backup scan can make
     * sure it is working from the latest list. Never publishes.
     */
    suspend fun pullIgnored(): Boolean = mutex.withLock {
        val chatId = storageChatId()
        val lists = mutableListOf<RemoteIgnoreList>()
        for (document in findStateDocuments(chatId)) {
            val read = read(document) as? RemoteFolderRead.Ok ?: continue
            lists += ignoreListIn(read.state.extra)
        }
        mergeIgnored(chatId, lists)
        true
    }

    /**
     * Sealed with the content key when encryption is on; older plaintext documents stay readable by
     * the magic header.
     */
    private fun seal(payload: ByteArray): ByteArray {
        val key = wrappedKeyRepository.get(CryptoKeys.CONTENT) ?: return payload
        return MAGIC + streamCrypto.encryptBytes(key, payload)
    }

    private fun unseal(blob: ByteArray): String? {
        if (!blob.copyOfRange(0, minOf(MAGIC.size, blob.size)).contentEquals(MAGIC)) {
            return String(blob, Charsets.UTF_8)
        }
        val key = wrappedKeyRepository.get(CryptoKeys.CONTENT) ?: return null
        return runCatching {
            String(
                streamCrypto.decryptBytes(key, blob.copyOfRange(MAGIC.size, blob.size)),
                Charsets.UTF_8
            )
        }.getOrNull()
    }

    /** Never publishes, so applying other devices' changes cannot echo back. */
    suspend fun pull(): Int = mutex.withLock {
        if (folderDao.pendingPublishCount() > 0) return@withLock 0
        val chatId = storageChatId()
        var remote: RemoteFolderState? = null
        val remoteIgnored = mutableListOf<RemoteIgnoreList>()
        for (document in findStateDocuments(chatId)) {
            val read = read(document) as? RemoteFolderRead.Ok ?: continue
            remote = combined(remote, read.state)
            remoteIgnored += ignoreListIn(read.state.extra)
        }
        val found = remote ?: return@withLock 0
        indexMessageId = found.indexMessageId
        mergeIgnored(chatId, remoteIgnored)
        applyLocally(chatId, merged(chatId, found))
    }

    private suspend fun read(document: RemoteDocument): RemoteFolderRead {
        var localPath: String? = null
        telegramClient.downloadDocument(document.remoteFileId).collect { event ->
            if (event is TelegramDownloadEvent.Completed) localPath = event.localPath
        }
        val blob = localPath?.let(::File)?.takeIf { it.exists() }?.readBytes()
        runCatching { telegramClient.deleteLocalCopy(document.remoteFileId) }
        if (blob == null) return RemoteFolderRead.Unavailable
        val payload = unseal(blob) ?: return RemoteFolderRead.Unreadable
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
                extra = next.extra + first.extra
            )
        }

    private suspend fun merged(chatId: Long, remote: RemoteFolderState?): RemoteFolderState =
        FolderStateMerge.merge(
            local = folderDao.allFolders(chatId).map { it.toEntry() },
            localDeleted = tombstoneDao.inChat(chatId).map {
                RemoteFolderTombstone(it.id, it.deletedAt)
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
        tombstoneDao.upsert(
            state.deleted.map { FolderTombstoneEntity(it.id, chatId, it.deletedAt) }
        )
        changed += folderMerger.mergeDuplicates(chatId)
        val all = folderDao.allFolders(chatId)
        for (deletion in state.deleted) {
            val folder = all.firstOrNull { it.id == deletion.id } ?: continue
            if (folder.changedAt > deletion.deletedAt ||
                hasNewerDescendant(folder.id, deletion.deletedAt, all)
            ) {
                SafeLog.d(TAG, "Kept deleted folder ${folder.id}: it changed after the deletion")
                continue
            }
            folderDao.delete(folder.id)
            changed++
        }
        return changed
    }

    /**
     * The ignore list rides inside the folder-state document's "extra" map, so a fresh install
     * learns which files must never upload before its first backup scan.
     *
     * Format 2 ([IGNORED_V2_KEY]) keeps every field plus tombstones, so two devices merge instead
     * of overwriting each other. When a key backup exists the list is sealed with the content key
     * ([IGNORED_SEALED_KEY]) and no plaintext copy is written, so file names and paths never sit
     * readable in Telegram even when file encryption is off. Without a key backup another device
     * could never open it, so it stays readable, together with the old triple format
     * ([IGNORED_EXTRA_KEY]) that earlier versions understand.
     */
    private fun withIgnoreList(
        base: Map<String, JsonElement>,
        entries: List<IgnoredFileEntity>,
        prefs: UserPreferences
    ): Map<String, JsonElement> {
        val v2 = buildJsonArray { entries.forEach { add(it.toIgnoreJson()) } }
        val sealKey = if (prefs.keyBackupCreated) {
            runCatching { wrappedKeyRepository.get(CryptoKeys.CONTENT) }.getOrNull()
        } else null
        if (sealKey != null) {
            val sealed = streamCrypto.encryptBytes(sealKey, v2.toString().toByteArray(Charsets.UTF_8))
            return base - IGNORED_EXTRA_KEY - IGNORED_V2_KEY +
                    (IGNORED_SEALED_KEY to JsonPrimitive(Base64.getEncoder().encodeToString(sealed)))
        }
        val legacy = buildJsonArray {
            entries.filter { it.removedAt == null }.forEach { entry ->
                add(JsonArray(listOf(
                    entry.path?.let { JsonPrimitive(it) } ?: JsonNull,
                    JsonPrimitive(entry.name),
                    JsonPrimitive(entry.sizeBytes)
                )))
            }
        }
        // A sealed list from a device that has the key stays as it is; this one cannot read it.
        return base + (IGNORED_V2_KEY to v2) + (IGNORED_EXTRA_KEY to legacy)
    }

    private fun IgnoredFileEntity.toIgnoreJson(): JsonObject = buildJsonObject {
        put("i", id)
        path?.let { put("p", it) }
        relativePath?.let { put("r", it) }
        relativePath?.substringBeforeLast('/', "")?.takeIf { it.isNotEmpty() }?.let { put("f", it) }
        put("n", name)
        put("s", sizeBytes)
        contentHash?.let { put("h", it) }
        put("c", createdAt)
        put("u", updatedAt)
        removedAt?.let { put("d", it) }
    }

    private class RemoteIgnoreList(
        val entries: List<IgnoredFileEntity>,
        /** Entries made by an older version: no id, no clock, no tombstones. */
        val legacy: List<IgnoredFileEntity>,
        /** The full list was readable, so anything local it lacks is news to the cloud. */
        val complete: Boolean
    )

    private fun ignoreListIn(extra: Map<String, JsonElement>): List<RemoteIgnoreList> {
        val lists = mutableListOf<RemoteIgnoreList>()
        (extra[IGNORED_SEALED_KEY] as? JsonPrimitive)?.content?.let { sealed ->
            val entries = runCatching {
                val key = wrappedKeyRepository.get(CryptoKeys.CONTENT) ?: return@runCatching null
                val json = String(
                    streamCrypto.decryptBytes(key, Base64.getDecoder().decode(sealed)),
                    Charsets.UTF_8
                )
                parseIgnoreV2(Json.parseToJsonElement(json))
            }.getOrNull()
            if (entries == null) SafeLog.w(TAG, "Sealed ignore list unreadable on this device")
            else lists += RemoteIgnoreList(entries, emptyList(), complete = true)
        }
        extra[IGNORED_V2_KEY]?.let { element ->
            runCatching { parseIgnoreV2(element) }.getOrNull()?.let {
                lists += RemoteIgnoreList(it, emptyList(), complete = true)
            }
        }
        if (lists.isEmpty()) {
            (extra[IGNORED_EXTRA_KEY] as? JsonArray)?.let { array ->
                lists += RemoteIgnoreList(emptyList(), parseIgnoreLegacy(array), complete = false)
            }
        }
        return lists
    }

    private fun parseIgnoreV2(element: JsonElement): List<IgnoredFileEntity> =
        (element as? JsonArray).orEmpty().mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            fun text(key: String) = (obj[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
            fun number(key: String) = text(key)?.toLongOrNull()
            val id = text("i") ?: return@mapNotNull null
            val name = text("n") ?: return@mapNotNull null
            val size = number("s") ?: return@mapNotNull null
            val created = number("c") ?: 0L
            IgnoredFileEntity(
                id = id,
                chatId = null,
                path = text("p"),
                name = name,
                sizeBytes = size,
                contentHash = text("h"),
                createdAt = created,
                relativePath = text("r"),
                updatedAt = number("u") ?: created,
                removedAt = number("d"),
                pendingPublish = false
            )
        }

    private fun parseIgnoreLegacy(array: JsonArray): List<IgnoredFileEntity> =
        array.mapNotNull { item ->
            val triple = item as? JsonArray ?: return@mapNotNull null
            if (triple.size != 3) return@mapNotNull null
            val name = (triple[1] as? JsonPrimitive)?.content ?: return@mapNotNull null
            val sizeBytes = (triple[2] as? JsonPrimitive)?.content?.toLongOrNull()
                ?: return@mapNotNull null
            val path = (triple[0] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
            IgnoredFileEntity(
                id = UUID.nameUUIDFromBytes("$path|$name|$sizeBytes".toByteArray()).toString(),
                chatId = null,
                path = path,
                name = name,
                sizeBytes = sizeBytes,
                contentHash = null,
                createdAt = 0L,
                relativePath = path?.let(::storageRelative),
                updatedAt = 0L
            )
        }

    /**
     * Merges by entry id; the side changed last wins, removals included. Nothing is ever cleared
     * wholesale any more, which is what used to wipe fresh ignores whenever an older list came
     * back from the channel. Local entries the cloud lacks are queued for the next upload.
     */
    private suspend fun mergeIgnored(chatId: Long, lists: List<RemoteIgnoreList>) {
        val local = ignoreDao.everything(chatId)
        val byId = local.associateBy { it.id }
        val incoming = mutableMapOf<String, IgnoredFileEntity>()
        lists.flatMap { it.entries }.forEach { entry ->
            val seen = incoming[entry.id]
            if (seen == null || entry.updatedAt > seen.updatedAt) incoming[entry.id] = entry
        }
        val writes = mutableListOf<IgnoredFileEntity>()
        incoming.values.forEach { remote ->
            val mine = byId[remote.id]
            if (mine == null || remote.updatedAt > mine.updatedAt) {
                writes += remote.copy(chatId = chatId, pendingPublish = false)
            }
        }
        lists.flatMap { it.legacy }.forEach { old ->
            val known = old.id in byId || old.id in incoming || local.any {
                it.name == old.name && it.sizeBytes == old.sizeBytes && it.path == old.path
            } || writes.any { it.id == old.id }
            if (!known) writes += old.copy(chatId = chatId, pendingPublish = true)
        }
        if (writes.isNotEmpty()) ignoreDao.upsertAll(writes)

        if (lists.any { it.complete }) {
            val cutoff = deletionCutoff()
            val missing = local.filter {
                it.id !in incoming && !it.pendingPublish && (it.removedAt ?: Long.MAX_VALUE) >= cutoff
            }.map { it.id }
            missing.chunked(SQL_BATCH).forEach { ignoreDao.markPending(it) }
        } else if (lists.isEmpty() && local.isNotEmpty()) {
            local.filterNot { it.pendingPublish }.map { it.id }
                .chunked(SQL_BATCH).forEach { ignoreDao.markPending(it) }
        }
    }

    private fun storageRelative(path: String): String =
        DriveFolderMapper.relativeFolder(path, storagePaths.externalStorageRoot?.absolutePath)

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
            found += page.documents.filter {
                it.fileName == RemoteFolderState.FILE_NAME ||
                        it.caption.startsWith(RemoteFolderState.MARKER)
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

    private suspend fun storageChatId(): Long {
        val prefs = settingsRepository.preferences.first()
        val chatId = telegramClient.ensureStorageChat(prefs.storageChatId)
        if (chatId != prefs.storageChatId) {
            settingsRepository.update { it.copy(storageChatId = chatId) }
        }
        return chatId
    }

    companion object {
        private const val TAG = "FolderStateSync"
        private const val IGNORED_EXTRA_KEY = "ig"
        private const val IGNORED_V2_KEY = "ig2"
        private const val IGNORED_SEALED_KEY = "ig2e"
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
