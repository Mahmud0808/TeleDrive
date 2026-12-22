package com.drdisagree.teledrive.desktop.media.player

import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URI

internal object FragmentedMp4 {

    private const val HEADER_BYTES = 16
    private const val MAX_TOP_BOXES = 16
    private const val MAX_MOOV_CHILDREN = 64
    private const val STREAM_BUDGET_MS = 3_000L

    fun playbackOptions(mrl: String): Array<String> =
        if (runCatching { isFragmented(mrl) }.getOrDefault(false)) arrayOf(":demux=avformat") else emptyArray()

    fun isFragmented(mrl: String): Boolean =
        if (mrl.startsWith("http://") || mrl.startsWith("https://")) {
            val deadline = System.currentTimeMillis() + STREAM_BUDGET_MS
            isFragmented { offset, count -> readHttp(mrl, offset, count, deadline) }
        } else {
            val file = File(mrl)
            if (!file.isFile) return false

            RandomAccessFile(file, "r").use { input ->
                isFragmented { offset, count -> readFile(input, offset, count) }
            }
        }

    fun isFragmented(read: (Long, Int) -> ByteArray?): Boolean {
        if (boxAt(read, 0L)?.type != "ftyp") return false

        var offset = 0L
        repeat(MAX_TOP_BOXES) {
            val box = boxAt(read, offset) ?: return false
            when (box.type) {
                "moof" -> return true
                "mdat" -> return false
                "moov" -> return hasChild(read, offset + box.headerSize, offset + box.size, "mvex")
            }

            if (box.size <= 0) return false
            offset += box.size
        }

        return false
    }

    private fun hasChild(read: (Long, Int) -> ByteArray?, start: Long, end: Long, type: String): Boolean {
        var offset = start
        repeat(MAX_MOOV_CHILDREN) {
            if (offset >= end) return false
            val box = boxAt(read, offset) ?: return false
            if (box.type == type) return true
            if (box.size <= 0) return false
            offset += box.size
        }

        return false
    }

    private fun boxAt(read: (Long, Int) -> ByteArray?, offset: Long): Box? {
        if (offset < 0) return null
        val header = read(offset, HEADER_BYTES) ?: return null
        if (header.size < 8) return null
        val size32 = uint32(header, 0)
        if ((4 until 8).any { header[it] !in PRINTABLE }) return null
        val type = String(header, 4, 4, Charsets.ISO_8859_1)

        return when (size32) {
            1L -> if (header.size < HEADER_BYTES) null else Box(type, uint64(header, 8), HEADER_BYTES)
            0L -> Box(type, Long.MAX_VALUE - offset, 8)
            else -> if (size32 < 8) null else Box(type, size32, 8)
        }
    }

    private fun readFile(input: RandomAccessFile, offset: Long, count: Int): ByteArray? {
        if (offset >= input.length()) return null
        input.seek(offset)
        val bytes = ByteArray(minOf(count.toLong(), input.length() - offset).toInt())
        input.readFully(bytes)
        return bytes
    }

    private fun readHttp(url: String, offset: Long, count: Int, deadline: Long): ByteArray? {
        val remaining = (deadline - System.currentTimeMillis()).toInt()
        if (remaining <= 0) return null

        val connection = URI(url).toURL().openConnection() as HttpURLConnection

        return try {
            connection.connectTimeout = remaining
            connection.readTimeout = remaining
            connection.setRequestProperty("Range", "bytes=$offset-${offset + count - 1}")
            if (connection.responseCode != HttpURLConnection.HTTP_PARTIAL) return null
            connection.inputStream.use { it.readNBytes(count) }
        } finally {
            connection.disconnect()
        }
    }

    private fun uint32(bytes: ByteArray, at: Int): Long =
        (0 until 4).fold(0L) { value, index -> (value shl 8) or (bytes[at + index].toLong() and 0xFF) }

    private fun uint64(bytes: ByteArray, at: Int): Long =
        (0 until 8).fold(0L) { value, index -> (value shl 8) or (bytes[at + index].toLong() and 0xFF) }

    private val PRINTABLE = 0x20.toByte()..0x7E.toByte()

    private class Box(val type: String, val size: Long, val headerSize: Int)
}
