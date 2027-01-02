package com.drdisagree.teledrive.presentation.search

import com.drdisagree.teledrive.domain.model.DriveFile

internal data class SearchSelection(
    val fileIds: Set<String>,
    val files: List<DriveFile>,
    val folderIds: Set<String>,
    val foldersCanFreeUpSpace: Boolean
)
