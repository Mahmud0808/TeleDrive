package com.drdisagree.teledrive.data.local.entity

/** One row of the duplicate-group aggregation queries. */
data class DuplicateGroupRow(
    val groupKey: String,
    val sizeBytes: Long,
    val count: Int,
    val totalBytes: Long
)
