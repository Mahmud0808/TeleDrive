package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.media.ThumbnailMemoryCache
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.dao.CacheDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.CacheEntryType
import com.drdisagree.teledrive.domain.repository.CacheRepository
import com.drdisagree.teledrive.domain.repository.CacheStats
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

class CacheRepositoryImpl(
    private val storagePaths: AppStoragePaths,
    private val telegramClient: TelegramClient,
    private val cacheDao: CacheDao,
    private val transferDao: TransferDao,
    private val thumbnailDao: ThumbnailDao,
    private val storageInspector: StorageInspector,
    private val thumbnailMemoryCache: ThumbnailMemoryCache
) : CacheRepository {

    private val stats = MutableStateFlow(CacheStats(0, 0, 0, 0, 0))

    override fun observeStats(): Flow<CacheStats> = stats

    override suspend fun refreshStats(): Unit = withContext(Dispatchers.IO) {
        stats.value = CacheStats(
            thumbnailBytes = thumbnailDao.totalSizeBytes(),
            previewBytes = cacheDao.sizeByType(CacheEntryType.PREVIEW),
            streamBytes = cacheDao.sizeByType(CacheEntryType.STREAM),
            tempBytes = cacheDao.sizeByType(CacheEntryType.TEMP) + stagingSize() + partSize() +
                    storageInspector.directorySize(uploadThumbsDir()),
            tdlibBytes = storageInspector.directorySize(tdlibFilesDir())
        )
    }

    override suspend fun clearThumbnails(): Unit = withContext(Dispatchers.IO) {
        thumbnailDir().deleteRecursively()
        thumbnailDao.deleteAll()
        thumbnailMemoryCache.clear()
        refreshStats()
    }

    override suspend fun clearLinkThumbnails(): Unit = withContext(Dispatchers.IO) {
        for (thumbnail in thumbnailDao.textFileThumbnails()) {
            if (!removeFile(thumbnail.path)) continue
            thumbnailDao.delete(thumbnail.fileId)
            thumbnailMemoryCache.remove(thumbnail.fileId)
        }

        refreshStats()
    }

    override suspend fun clearTemp(): Unit = withContext(Dispatchers.IO) {
        clearType(CacheEntryType.TEMP)
        if (!transferDao.hasRunning()) {
            stagingDir().deleteRecursively()
            assemblyDir().deleteRecursively()
            uploadThumbsDir().deleteRecursively()
        }

        refreshStats()
    }

    override suspend fun clearAll(): Unit = withContext(Dispatchers.IO) {
        clearThumbnails()
        clearType(CacheEntryType.PREVIEW)
        clearType(CacheEntryType.STREAM)
        clearTemp()
        runCatching { telegramClient.clearDownloadedFiles() }
            .onFailure { SafeLog.w(TAG, "Clearing Telegram's downloads failed", it) }

        refreshStats()
    }

    override suspend fun enforceLimit(maxBytes: Long): Unit = withContext(Dispatchers.IO) {
        refreshStats()
        trimTelegramFiles(maxBytes)

        var total = stats.value.totalBytes - stats.value.tdlibBytes
        if (total <= maxBytes) return@withContext

        var batch = 32
        while (total > maxBytes) {
            val victims = cacheDao.leastRecentlyUsed(batch)
            if (victims.isEmpty()) break

            var removed = 0
            for (victim in victims) {
                if (!removeFile(victim.path)) continue
                cacheDao.delete(victim.path)
                removed++
                total -= victim.sizeBytes
                if (total <= maxBytes) break
            }

            if (removed == 0) {
                if (victims.size < batch) break
                batch *= 2
            }
        }

        batch = 64
        while (total > maxBytes) {
            val victims = thumbnailDao.leastRecentlyUsed(batch)
            if (victims.isEmpty()) break

            var removed = 0
            for (victim in victims) {
                if (!removeFile(victim.path)) continue
                thumbnailDao.delete(victim.fileId)
                removed++
                total -= victim.sizeBytes
                if (total <= maxBytes) break
            }

            if (removed == 0) {
                if (victims.size < batch) break
                batch *= 2
            }
        }

        refreshStats()
    }

    private suspend fun trimTelegramFiles(maxBytes: Long) {
        val current = stats.value
        val otherBytes = current.totalBytes - current.tdlibBytes
        val target = when {
            storageInspector.isLow() -> 0
            current.totalBytes > maxBytes -> (maxBytes - otherBytes).coerceAtLeast(0)
            else -> return
        }
        if (current.tdlibBytes <= 0 || transferDao.hasStartedDownload()) return

        runCatchingCancellable { telegramClient.trimDownloadedFiles(target) }
            .onFailure { SafeLog.w(TAG, "Trimming Telegram's downloads failed", it) }

        refreshStats()
    }

    private suspend fun clearType(type: CacheEntryType) {
        for (entry in cacheDao.byType(type)) {
            if (removeFile(entry.path)) cacheDao.delete(entry.path)
        }
    }

    private fun removeFile(path: String): Boolean = File(path).let { it.delete() || !it.exists() }

    private fun thumbnailDir(): File = File(storagePaths.cacheDir, "thumbnails")

    private fun stagingDir(): File = File(storagePaths.cacheDir, "staging")

    private fun stagingSize(): Long = storageInspector.directorySize(stagingDir())

    private fun partsDir(): File = File(storagePaths.cacheDir, "parts")

    private fun assemblyDir(): File = File(storagePaths.cacheDir, "assembly")

    private fun partSize(): Long =
        storageInspector.directorySize(partsDir()) +
                storageInspector.directorySize(assemblyDir())

    private fun uploadThumbsDir(): File = File(storagePaths.cacheDir, "upload-thumbs")

    private fun tdlibFilesDir(): File = File(File(storagePaths.filesDir, "tdlib"), "files")

    private companion object {
        const val TAG = "CacheRepository"
    }
}
