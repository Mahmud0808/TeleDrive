package com.drdisagree.teledrive.core.files

import java.io.File

class StorageInspector(
    private val storagePaths: AppStoragePaths
) {

    fun availableBytes(directory: File = storagePaths.filesDir): Long = runCatching {
        directory.usableSpace
    }.getOrDefault(0L)

    fun hasRoomFor(bytes: Long, directory: File = storagePaths.filesDir): Boolean =
        directory.totalSpace == 0L || availableBytes(directory) >= bytes

    fun isLow(directory: File = storagePaths.filesDir): Boolean =
        availableBytes(directory) < minOf(directory.totalSpace / LOW_SPACE_FRACTION, LOW_SPACE_MAX_BYTES)

    fun cacheSizeBytes(): Long = directorySize(storagePaths.cacheDir) +
            (storagePaths.externalCacheDir?.let(::directorySize) ?: 0L)

    fun directorySize(directory: File): Long {
        if (!directory.exists()) return 0L

        return directory.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
    }

    private companion object {
        const val LOW_SPACE_FRACTION = 20
        const val LOW_SPACE_MAX_BYTES = 500L * 1024 * 1024
    }
}
