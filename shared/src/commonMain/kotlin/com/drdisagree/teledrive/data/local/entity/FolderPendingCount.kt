package com.drdisagree.teledrive.data.local.entity

/** One row of the per-folder pending-upload count query. */
data class FolderPendingCount(
    val folderId: String,
    val count: Int
)
