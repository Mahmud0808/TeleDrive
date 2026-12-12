package com.drdisagree.teledrive.core.transfer

data class BackupSessionCounts(
    val totalFiles: Int,
    val completedFiles: Int,
    val failedFiles: Int,
    val totalBytes: Long,
    val transferredBytes: Long,
    val settled: Boolean,
    val allPaused: Boolean
)
