package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DriveFolderMapper
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.data.local.dao.IgnoreDao
import com.drdisagree.teledrive.data.local.entity.IgnoredFileEntity
import com.drdisagree.teledrive.data.mapper.toDomain
import com.drdisagree.teledrive.domain.model.IgnoredFile
import com.drdisagree.teledrive.domain.repository.IgnoreRepository
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

@OptIn(ExperimentalCoroutinesApi::class)
class IgnoreRepositoryImpl(
    private val ignoreDao: IgnoreDao,
    private val activeChannel: ActiveChannel,
    private val storagePaths: AppStoragePaths,
    private val publishScheduler: PublishScheduler,
    private val folderStateSynchronizer: FolderStateSynchronizer
) : IgnoreRepository {

    private val refreshLock = Mutex()

    @Volatile
    private var refreshedChat: Long? = null

    @Volatile
    private var refreshedAt = 0L

    override fun observeAll(): Flow<List<IgnoredFile>> =
        activeChannel.observe().flatMapLatest { chatId ->
            ignoreDao.observeAll(chatId).map { list -> list.map { it.toDomain() } }
        }

    override suspend fun snapshot(): List<IgnoredFile> =
        ignoreDao.all(activeChannel.id()).map { it.toDomain() }

    override suspend fun add(path: String?, name: String, sizeBytes: Long, contentHash: String?) {
        val chatId = activeChannel.id()
        val already = ignoreDao.all(chatId).any { entry ->
            !entry.toDomain().isPathOnly && entry.name == name && entry.sizeBytes == sizeBytes &&
                    (entry.path == path || path == null)
        }
        if (already) return
        insert(chatId, path, name, sizeBytes, contentHash)
    }

    override suspend fun removeMatching(path: String?, name: String, sizeBytes: Long) {
        val changed = ignoreDao.removeMatching(
            activeChannel.id(), path, name, sizeBytes, System.currentTimeMillis()
        )
        if (changed > 0) publishScheduler.kick()
    }

    override suspend fun addPathOnly(path: String, name: String, contentHash: String?) {
        val chatId = activeChannel.id()
        if (ignoreDao.all(chatId).any { it.path == path && it.sizeBytes == IgnoredFile.PATH_ONLY_SIZE }) {
            return
        }
        insert(chatId, path, name, IgnoredFile.PATH_ONLY_SIZE, contentHash)
    }

    override suspend fun removePathOnly(path: String) {
        val changed = ignoreDao.removePathOnly(
            activeChannel.id(), path, IgnoredFile.PATH_ONLY_SIZE, System.currentTimeMillis()
        )
        if (changed > 0) publishScheduler.kick()
    }

    override suspend fun restore(chatId: Long, entries: List<IgnoredFile>) {
        ignoreDao.clear(chatId)
        val now = System.currentTimeMillis()
        ignoreDao.upsertAll(
            entries.map { entry ->
                IgnoredFileEntity(
                    id = UUID.randomUUID().toString(),
                    chatId = chatId,
                    path = entry.path,
                    name = entry.name,
                    sizeBytes = entry.sizeBytes,
                    contentHash = entry.contentHash,
                    createdAt = entry.createdAt,
                    relativePath = entry.relativePath ?: entry.path?.let(::storageRelative),
                    updatedAt = now,
                    pendingPublish = true
                )
            }
        )
        publishScheduler.kick()
    }

    override suspend fun isIgnored(path: String?, name: String, sizeBytes: Long): Boolean {
        val entries = ignoreDao.all(activeChannel.id())
        if (entries.isEmpty()) return false
        return entries.any { it.toDomain().matches(path.orEmpty(), name, sizeBytes) }
    }

    override suspend fun refreshFromCloud() {
        val chatId = activeChannel.id() ?: return
        refreshLock.withLock {
            val now = System.currentTimeMillis()
            if (refreshedChat == chatId && now - refreshedAt in 0 until REFRESH_INTERVAL_MS) {
                return
            }
            runCatching {
                withTimeout(REFRESH_TIMEOUT_MS) { folderStateSynchronizer.pullIgnored() }
            }
                .onSuccess {
                    refreshedChat = chatId
                    refreshedAt = now
                }
                .onFailure { SafeLog.w(TAG, "Ignore list refresh failed", it) }
            if (folderStateSynchronizer.hasPendingIgnoreChanges()) publishScheduler.kick()
        }
    }

    private suspend fun insert(
        chatId: Long?,
        path: String?,
        name: String,
        sizeBytes: Long,
        contentHash: String?
    ) {
        val now = System.currentTimeMillis()
        ignoreDao.upsert(
            IgnoredFileEntity(
                id = UUID.randomUUID().toString(),
                chatId = chatId,
                path = path,
                name = name,
                sizeBytes = sizeBytes,
                contentHash = contentHash,
                createdAt = now,
                relativePath = path?.let(::storageRelative),
                updatedAt = now,
                pendingPublish = true
            )
        )
        publishScheduler.kick()
    }

    private fun storageRelative(path: String): String =
        DriveFolderMapper.relativeFolder(path, storagePaths.externalStorageRoot?.absolutePath)

    private companion object {
        const val TAG = "IgnoreRepository"
        const val REFRESH_INTERVAL_MS = 15L * 60 * 1000
        const val REFRESH_TIMEOUT_MS = 30_000L
    }
}
