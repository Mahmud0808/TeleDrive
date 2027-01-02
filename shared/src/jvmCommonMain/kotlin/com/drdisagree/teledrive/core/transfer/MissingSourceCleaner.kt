package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.SecureFileDeleter
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.data.local.dao.BackupDao
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import java.io.File

class MissingSourceCleaner(
    private val fileDao: FileDao,
    private val transferDao: TransferDao,
    private val backupDao: BackupDao,
    private val partUploader: PartUploader,
    private val thumbnailDao: ThumbnailDao,
    private val secureFileDeleter: SecureFileDeleter,
    private val backupSessionTracker: BackupSessionTracker,
    private val storagePaths: AppStoragePaths
) {

    suspend fun sweep(): Int {
        val missing = fileDao.unsentLocalCopies()
            .filter { isGone(File(it.localPath)) }
            .map { it.id }
        if (missing.isEmpty()) return 0

        SafeLog.w(TAG, "Removing ${missing.size} unsent files whose source is gone")
        purge(missing)
        return missing.size
    }

    suspend fun sweepParts() {
        val fileIds = partUploader.idleScratchFileIds()
        if (fileIds.isEmpty()) return

        val unfinished = transferDao.unfinishedFileIds(fileIds.toList()).toSet()
        (fileIds - unfinished).forEach { partUploader.deleteScratchParts(it) }
    }

    suspend fun sweepDrive(chatId: Long?): Int {
        val lost = chatId?.let { fileDao.fileIdsWithoutCopy(it) }.orEmpty() + inDeletedFolders()

        if (lost.isNotEmpty()) {
            SafeLog.w(TAG, "Removing ${lost.size} unsent files with no copy left")
            purge(lost)
        }

        return lost.size + sweep()
    }

    private suspend fun inDeletedFolders(): List<String> {
        val mainStorage = storagePaths.externalStorageRoot?.takeIf { it.listFiles() != null }

        return fileDao.unsentLocalCopies()
            .filter { isInDeletedFolder(File(it.localPath), mainStorage) }
            .map { it.id }
    }

    suspend fun purge(fileIds: List<String>) {
        val sessions = mutableSetOf<String>()

        fileIds.chunked(SQL_BATCH).forEach { chunk ->
            sessions += transferDao.sessionsForFiles(chunk)

            for (id in chunk) {
                thumbnailDao.byFileId(id)?.let { thumb ->
                    secureFileDeleter.delete(File(thumb.path))
                    thumbnailDao.delete(id)
                }
            }

            chunk.forEach { partUploader.discardParts(it) }
            transferDao.deleteForFiles(chunk)
            backupDao.deleteRecordsForFiles(chunk)
            fileDao.deleteByIds(chunk)
        }

        sessions.forEach { backupSessionTracker.refresh(it) }
    }

    companion object {
        private const val TAG = "MissingSourceCleaner"
        private const val SQL_BATCH = 500

        fun isGone(source: File): Boolean =
            !source.exists() && source.parentFile?.exists() == true
    }
}
