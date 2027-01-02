package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.repository.FileRepository
import kotlinx.coroutines.flow.first

internal suspend fun FileRepository.findFolders(query: String): List<List<DriveFolder>> =
    searchFolders(query, showHidden = false, showArchived = true).first()
        .map { observeFolderPath(it.id).first() }
        .filter { path -> path.isNotEmpty() && path.none { it.isTrashed } }
