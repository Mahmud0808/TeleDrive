package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.domain.repository.FileRepository

private const val MAX_FOLDER_DEPTH = 64

suspend fun FileRepository.folderPathOf(folderId: String?): String {
    val names = ArrayDeque<String>()
    var current = folderId?.let { getFolder(it) }
    var depth = 0

    while (current != null && depth++ < MAX_FOLDER_DEPTH) {
        names.addFirst(current.name)
        current = current.parentId?.let { getFolder(it) }
    }

    return "/" + names.joinToString("/")
}
