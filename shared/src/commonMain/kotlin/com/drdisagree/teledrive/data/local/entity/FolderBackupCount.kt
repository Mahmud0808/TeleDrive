package com.drdisagree.teledrive.data.local.entity

/**
 * One row of the per-folder backup summary: how many live files sit directly in the folder and
 * how many of those still have no copy in the channel.
 */
data class FolderBackupCount(
    val folderId: String,
    val total: Int,
    val pending: Int
)
