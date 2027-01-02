package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.repository.FileRepository

@Suppress("TooManyFunctions")
class GuardedFileRepository(
    private val files: FileRepositoryImpl,
    private val guard: DriveEditGuard
) : FileRepository by files {

    override suspend fun createFolder(parentId: String?, name: String): AppResult<DriveFolder> =
        guard.edit { files.createFolder(parentId, name) }

    override suspend fun renameFile(id: String, newName: String): AppResult<Unit> =
        guard.edit { files.renameFile(id, newName) }

    override suspend fun renameFolder(id: String, newName: String): AppResult<Unit> =
        guard.edit { files.renameFolder(id, newName) }

    override suspend fun moveFiles(ids: List<String>, targetFolderId: String?): AppResult<Unit> =
        guard.edit { files.moveFiles(ids, targetFolderId) }

    override suspend fun copyFiles(ids: List<String>, targetFolderId: String?): AppResult<Int> =
        guard.edit { files.copyFiles(ids, targetFolderId) }

    override suspend fun moveFolder(id: String, targetParentId: String?): AppResult<Unit> =
        guard.edit { files.moveFolder(id, targetParentId) }

    override suspend fun setFilesFavorite(ids: List<String>, favorite: Boolean) {
        if (guard.allowsEditing()) files.setFilesFavorite(ids, favorite)
    }

    override suspend fun setFilesHidden(ids: List<String>, hidden: Boolean) {
        if (guard.allowsEditing()) files.setFilesHidden(ids, hidden)
    }

    override suspend fun setFilesArchived(ids: List<String>, archived: Boolean) {
        if (guard.allowsEditing()) files.setFilesArchived(ids, archived)
    }

    override suspend fun setFolderFavorite(id: String, favorite: Boolean) {
        if (guard.allowsEditing()) files.setFolderFavorite(id, favorite)
    }

    override suspend fun setFolderHidden(id: String, hidden: Boolean) {
        if (guard.allowsEditing()) files.setFolderHidden(id, hidden)
    }

    override suspend fun setFolderArchived(id: String, archived: Boolean) {
        if (guard.allowsEditing()) files.setFolderArchived(id, archived)
    }

    override suspend fun setFolderIcon(id: String, icon: String?) {
        if (guard.allowsEditing()) files.setFolderIcon(id, icon)
    }

    override suspend fun importLocalFile(
        localPath: String,
        folderId: String?,
        displayName: String?
    ): AppResult<DriveFile> =
        guard.edit { files.importLocalFile(localPath, folderId, displayName) }

    override suspend fun saveNote(
        fileId: String?,
        folderId: String?,
        title: String,
        body: String
    ): AppResult<String> =
        guard.edit { files.saveNote(fileId, folderId, title, body) }

    override suspend fun resolveImportFolder(relativePath: String, parentId: String?): String? =
        if (guard.allowsEditing()) files.resolveImportFolder(relativePath, parentId) else null

    override suspend fun reviveTrashedCopy(localPath: String, folderId: suspend () -> String?): DriveFile? =
        if (guard.allowsEditing()) files.reviveTrashedCopy(localPath, folderId) else null
}
