package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.files.StorageInspector

internal class StreamLimit(
    private val maxBytes: Long,
    private val storageInspector: StorageInspector
) {

    fun reached(downloadedBytes: Long): Boolean =
        downloadedBytes >= maxBytes ||
                (downloadedBytes >= RangeDownload.READ_AHEAD_BYTES && storageInspector.isLow())

    fun hasRoomFor(bytes: Long): Boolean = storageInspector.hasRoomFor(bytes + SPARE_BYTES)

    private companion object {
        const val SPARE_BYTES = 16L * 1024 * 1024
    }
}
