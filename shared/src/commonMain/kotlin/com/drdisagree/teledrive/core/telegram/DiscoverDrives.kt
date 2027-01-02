package com.drdisagree.teledrive.core.telegram

suspend fun discoverDrives(
    namedFirst: Boolean,
    hasNamedDrive: Boolean,
    search: suspend (namedOnly: Boolean) -> List<StorageChannel>
): List<StorageChannel> {
    if (namedFirst) {
        val named = search(true)
        if (named.isNotEmpty() || hasNamedDrive) return named
    }

    return search(false)
}
