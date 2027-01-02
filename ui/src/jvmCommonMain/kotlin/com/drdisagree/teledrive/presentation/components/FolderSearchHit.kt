package com.drdisagree.teledrive.presentation.components

import com.drdisagree.teledrive.domain.model.DriveFolder

data class FolderSearchHit(
    val folder: DriveFolder,
    val path: List<DriveFolder>
) {
    val ancestors: List<DriveFolder>
        get() = path.dropLast(1)

    val parentPath: String
        get() = ancestors.joinToString(PATH_SEPARATOR) { it.name }

    private companion object {
        const val PATH_SEPARATOR = " / "
    }
}
