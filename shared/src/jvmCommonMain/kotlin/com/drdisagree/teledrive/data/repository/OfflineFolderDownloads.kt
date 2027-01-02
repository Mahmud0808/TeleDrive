package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlinx.coroutines.flow.first

internal class OfflineFolderDownloads(
    private val folderDao: FolderDao,
    private val transferRepository: TransferRepository
) {

    suspend fun start(folderId: String?, added: suspend () -> List<FileEntity>) {
        if (folderId == null || !isKeptOffline(folderId)) return

        added()
            .filter { it.localPath == null && it.remoteFileId != null && it.trashedAt == null }
            .forEach { transferRepository.enqueueDownload(it.id) }
    }

    private suspend fun isKeptOffline(folderId: String): Boolean =
        folderDao.observePath(folderId).first().any { it.isAvailableOffline }
}
