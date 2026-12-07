package com.drdisagree.teledrive.domain.model

/**
 * A file the user marked as "never upload again". Survives rescan, cloud deletion, an app
 * reinstall and a login on another device, because the list is synced into the drive channel's
 * folder-state document. Only "Remove ignore" brings the file back into backups.
 */
data class IgnoredFile(
    val id: String,
    val chatId: Long?,
    val path: String?,
    val name: String,
    val sizeBytes: Long,
    val contentHash: String?,
    val createdAt: Long,
    /** Path below the storage root, e.g. `DCIM/Camera/a.jpg`; matches on any device. */
    val relativePath: String? = null
) {
    /**
     * Matches the exact path, the same storage-relative location (another phone, or a different
     * storage mount), or the same name and size when the file moved. Content hash would be
     * stronger, but hashing every scanned file would make the backup scan crawl.
     */
    fun matches(absolutePath: String, fileName: String, fileSizeBytes: Long): Boolean {
        if (path != null && path == absolutePath) return true
        if (relativeMatches(absolutePath)) return true
        if (isPathOnly) return false
        return name == fileName && sizeBytes == fileSizeBytes
    }

    /**
     * Only a relative path with at least one folder is used, so a file called `a.jpg` in the
     * storage root never matches every `a.jpg` anywhere.
     */
    private fun relativeMatches(absolutePath: String): Boolean {
        val relative = relativePath?.trim('/')?.takeIf { '/' in it } ?: return false
        return absolutePath.replace('\\', '/').endsWith("/$relative")
    }

    /**
     * Entries made by the duplicate cleanup ignore one exact location only. Copies share their
     * name and size, so the usual name-and-size fallback would also ignore the copy that was kept.
     */
    val isPathOnly: Boolean get() = sizeBytes == PATH_ONLY_SIZE

    companion object {
        /** Stored in [sizeBytes] to mark a path-only entry; real sizes are never negative. */
        const val PATH_ONLY_SIZE = -1L
    }
}
