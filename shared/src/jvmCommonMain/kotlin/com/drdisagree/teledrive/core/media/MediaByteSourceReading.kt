package com.drdisagree.teledrive.core.media

suspend fun MediaByteSource.readFully(): ByteArray? {
    val total = size()
    if (total <= 0 || total > Int.MAX_VALUE) return null

    val bytes = ByteArray(total.toInt())
    var position = 0
    while (position < total) {
        val chunk = read(position.toLong(), minOf(READ_CHUNK_BYTES, bytes.size - position))
        if (chunk.isEmpty() || chunk.size > bytes.size - position) return null
        chunk.copyInto(bytes, position)
        position += chunk.size
    }

    return bytes
}

private const val READ_CHUNK_BYTES = 512 * 1024
