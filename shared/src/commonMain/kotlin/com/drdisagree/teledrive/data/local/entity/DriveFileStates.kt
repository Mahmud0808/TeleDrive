package com.drdisagree.teledrive.data.local.entity

data class DriveFileStates(
    val total: Int,
    val visible: Int,
    val trashed: Int,
    val hidden: Int,
    val archived: Int,
    val uploaded: Int,
    val queued: Int,
    val elsewhere: Int,
    val finishedBackups: Int,
    val finishedWithoutFile: Int
)
