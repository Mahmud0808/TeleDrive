package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.crypto.SecureFileDeleter
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.media.ThumbnailMemoryCache
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.transfer.BackupSessionTracker
import com.drdisagree.teledrive.core.transfer.MissingSourceCleaner
import com.drdisagree.teledrive.data.local.dao.CacheDao
import com.drdisagree.teledrive.data.local.dao.CaptionOverrideDao
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.dao.PendingDeleteDao
import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DriveDataCleaner(
    private val storagePaths: AppStoragePaths,
    private val telegramClient: TelegramClient,
    private val channelDao: StorageChannelDao,
    private val fileDao: FileDao,
    private val filePartDao: FilePartDao,
    private val thumbnailDao: ThumbnailDao,
    private val cacheDao: CacheDao,
    private val transferDao: TransferDao,
    private val pendingDeleteDao: PendingDeleteDao,
    private val captionOverrideDao: CaptionOverrideDao,
    private val thumbnailMemoryCache: ThumbnailMemoryCache,
    private val missingSourceCleaner: MissingSourceCleaner,
    private val backupSessionTracker: BackupSessionTracker,
    private val secureFileDeleter: SecureFileDeleter
) {

    suspend fun clear(chatId: Long): Unit = withContext(Dispatchers.IO) {
        transferDao.cancelDrive(chatId, System.currentTimeMillis())
        backupSessionTracker.refreshActive()

        val appCopies = channelDao.localPaths(chatId).filter(::isAppCopy)
        channelDao.fileIds(chatId).chunked(SQL_BATCH).forEach { clearCached(it) }

        channelDao.deleteFiles(chatId)
        channelDao.deleteFolders(chatId)
        pendingDeleteDao.clearDrive(chatId)
        captionOverrideDao.clearDrive(chatId)

        appCopies.filterNot { fileDao.isLocalPathLinked(it) }
            .forEach { secureFileDeleter.delete(File(it)) }

        missingSourceCleaner.sweepParts()
    }

    suspend fun clearDownloads(chatId: Long) {
        runCatchingCancellable { telegramClient.clearDriveDownloads(chatId) }
            .onFailure { SafeLog.w(TAG, "Clearing a removed drive's downloads failed", it) }
    }

    private suspend fun clearCached(fileIds: List<String>) {
        for (thumbnail in thumbnailDao.byFileIds(fileIds)) {
            if (removeFile(thumbnail.path)) thumbnailDao.delete(thumbnail.fileId)
        }

        for (entry in cacheDao.byFileIds(fileIds)) {
            if (removeFile(entry.path)) cacheDao.delete(entry.path)
        }

        fileIds.forEach(thumbnailMemoryCache::remove)
        filePartDao.deleteFor(fileIds)
    }

    private fun isAppCopy(path: String): Boolean {
        val directory = File(path).parentFile ?: return false
        return APP_COPY_DIRS.any { directory == File(storagePaths.filesDir, it) }
    }

    private fun removeFile(path: String): Boolean = File(path).let { it.delete() || !it.exists() }

    private companion object {
        const val TAG = "DriveDataCleaner"
        const val SQL_BATCH = 500
        val APP_COPY_DIRS = listOf("imports", "notes")
    }
}
