package com.drdisagree.teledrive.core.transfer

data class DriveTransferProgress(
    val chatId: Long?,
    val position: Int,
    val total: Int,
    val percent: Int,
    val speedBytesPerSecond: Long,
    val currentName: String,
    val runningCount: Int,
    val uploading: Boolean,
    val downloading: Boolean
)
