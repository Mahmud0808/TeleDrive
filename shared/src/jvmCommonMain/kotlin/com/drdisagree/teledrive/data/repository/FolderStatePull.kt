package com.drdisagree.teledrive.data.repository

data class FolderStatePull(
    val folderChanges: Int = 0,
    val changedOverrides: Set<Long> = emptySet()
)
