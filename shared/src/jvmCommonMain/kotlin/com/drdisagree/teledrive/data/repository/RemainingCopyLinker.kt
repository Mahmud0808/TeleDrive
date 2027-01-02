package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal class RemainingCopyLinker(
    private val fileDao: FileDao,
    private val downloadWriter: DownloadWriter,
    private val folderPathResolver: FolderPathResolver,
    private val settingsRepository: SettingsRepository
) {

    suspend fun link(files: List<FileEntity>) {
        val keepsFolders = settingsRepository.preferences.first().keepFolderStructure

        for (file in files) {
            val folderPath = if (keepsFolders) folderPathResolver.pathOf(file.folderId) else null
            val copy = findCopy(file, folderPath) ?: continue
            if (!fileDao.isLocalPathLinked(copy)) fileDao.setLocalPath(file.id, copy)
        }
    }

    private suspend fun findCopy(file: FileEntity, folderPath: String?): String? {
        val contentHash = file.contentHash ?: return null

        return withContext(Dispatchers.IO) {
            downloadWriter.findCopy(file.name, folderPath, file.sizeBytes, contentHash)
        }
    }
}
