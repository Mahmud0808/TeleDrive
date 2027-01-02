package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.presentation.components.FolderSearchHit
import kotlinx.coroutines.flow.first

internal class FolderPickerSearch(
    private val fileRepository: FileRepository
) {

    suspend fun search(
        query: String,
        excludedFolderIds: Set<String> = emptySet()
    ): List<FolderSearchHit> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val matches = fileRepository.searchFolders(
            nameQuery = trimmed,
            showHidden = true,
            showArchived = true
        ).first()

        return matches.mapNotNull { folder ->
            val path = fileRepository.observeFolderPath(folder.id).first()
            if (isAllowed(folder, path, excludedFolderIds)) {
                FolderSearchHit(folder = folder, path = path)
            } else {
                null
            }
        }
    }

    private fun isAllowed(
        folder: DriveFolder,
        path: List<DriveFolder>,
        excludedFolderIds: Set<String>
    ): Boolean = !folder.isTrashed &&
        folder.id !in excludedFolderIds &&
        hasCompletePath(folder, path) &&
        path.none { node -> node.id in excludedFolderIds || node.isTrashed }

    private fun hasCompletePath(folder: DriveFolder, path: List<DriveFolder>): Boolean =
        path.isNotEmpty() &&
            path.last().id == folder.id &&
            path.first().parentId == null
}
