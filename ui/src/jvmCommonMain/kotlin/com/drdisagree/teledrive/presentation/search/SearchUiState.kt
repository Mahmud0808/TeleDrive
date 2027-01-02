package com.drdisagree.teledrive.presentation.search

import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.components.SelectionCapabilities

data class SearchUiState(
    val query: String = "",
    val filters: SearchFilters = SearchFilters(),
    val folders: List<DriveFolder> = emptyList(),
    val archivedFolderIds: Set<String> = emptySet(),
    val searched: Boolean = false,
    val selection: Set<String> = emptySet(),
    val selectedFiles: List<DriveFile> = emptyList(),
    val folderSelection: Set<String> = emptySet(),
    val foldersCanFreeUpSpace: Boolean = false,
    val scopeName: String? = null,
    val scoped: Boolean = false
) {
    val selectionMode: Boolean get() = selection.isNotEmpty() || folderSelection.isNotEmpty()
    val selectionCount: Int get() = selection.size + folderSelection.size
    val folderInSelection: Boolean get() = folderSelection.isNotEmpty()
    val selectedFolders: List<DriveFolder> get() = folders.filter { it.id in folderSelection }

    val capabilities: SelectionCapabilities get() = SelectionCapabilities.of(selectedFiles)
    val soleFolderId: String? get() = selectedFiles.singleOrNull()?.folderId

    val allSelectedAvailableOffline: Boolean
        get() = allSelected({ it.isAvailableOffline }, { it.isAvailableOffline })

    val allSelectedFavorite: Boolean get() = allSelected({ it.isFavorite }, { it.isFavorite })
    val allSelectedHidden: Boolean get() = allSelected({ it.isHidden }, { it.isHidden })
    val allSelectedArchived: Boolean get() = allSelected({ it.isArchived }, { it.isArchived })

    fun isArchived(file: DriveFile): Boolean = file.isArchived || file.folderId in archivedFolderIds

    private fun allSelected(file: (DriveFile) -> Boolean, folder: (DriveFolder) -> Boolean): Boolean =
        selectionMode && selectedFiles.all(file) && selectedFolders.all(folder)
}
