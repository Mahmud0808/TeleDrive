package com.drdisagree.teledrive.domain.model

/**
 * Files that are copies of each other: matched by content hash first, and by name plus size for
 * files that have no hash yet. [wastedBytes] is the space the extra copies take.
 */
data class DuplicateGroup(
    val key: String,
    val name: String,
    val sizeBytes: Long,
    val files: List<DriveFile>,
    val wastedBytes: Long
) {
    val isContentMatch: Boolean get() = key.startsWith("hash:")
    val count: Int get() = files.size
}
