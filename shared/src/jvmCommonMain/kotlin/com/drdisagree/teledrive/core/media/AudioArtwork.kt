package com.drdisagree.teledrive.core.media

import java.io.File
import java.io.RandomAccessFile

object AudioArtwork {

    private const val MAX_TAG_BYTES = 32 * 1024 * 1024
    private const val MAX_ATOM_DEPTH = 8

    fun extract(file: File): ByteArray? {
        if (!file.isFile) return null
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val magic = ByteArray(8)
                if (raf.length() < magic.size) return@use null
                raf.readFully(magic)

                when {
                    magic.startsWith("ID3") -> id3Picture(raf)
                    magic.startsWith("fLaC") -> flacPicture(raf)
                    String(magic, 4, 4, Charsets.ISO_8859_1) == "ftyp" -> mp4Cover(raf)
                    else -> null
                }
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun id3Picture(raf: RandomAccessFile): ByteArray? {
        raf.seek(0)
        val header = ByteArray(10).also(raf::readFully)
        val major = header[3].toInt()
        val flags = header[5].toInt()
        val tagSize = syncSafe(header, 6)
        if (tagSize <= 0 || tagSize > MAX_TAG_BYTES) return null

        val tag = ByteArray(tagSize).also(raf::readFully)
        var position = 0
        if (major >= 3 && flags and 0x40 != 0) {
            val extended = if (major == 4) syncSafe(tag, 0) else int32(tag, 0) + 4
            position += extended
        }

        val idLength = if (major == 2) 3 else 4
        val headerLength = if (major == 2) 6 else 10

        while (position + headerLength <= tag.size) {
            val id = String(tag, position, idLength, Charsets.ISO_8859_1)
            if (id[0] == '\u0000') break
            val size = when (major) {
                2 -> int24(tag, position + 3)
                4 -> syncSafe(tag, position + 4)
                else -> int32(tag, position + 4)
            }

            val start = position + headerLength
            if (size <= 0 || start + size > tag.size) break
            if (id == "APIC" || id == "PIC") {
                return id3PictureData(tag, start, size, major == 2)
            }

            position = start + size
        }

        return null
    }

    private fun id3PictureData(tag: ByteArray, start: Int, size: Int, legacy: Boolean): ByteArray? {
        val end = start + size
        val encoding = tag[start].toInt()
        var cursor = start + 1
        cursor = if (legacy) cursor + 3 else terminatorEnd(tag, cursor, end, wide = false)
        cursor += 1
        cursor = terminatorEnd(tag, cursor, end, wide = encoding == 1 || encoding == 2)
        if (cursor >= end) return null
        return tag.copyOfRange(cursor, end)
    }

    private fun terminatorEnd(bytes: ByteArray, from: Int, end: Int, wide: Boolean): Int {
        var index = from
        if (wide) {
            while (index + 1 < end) {
                if (bytes[index].toInt() == 0 && bytes[index + 1].toInt() == 0) return index + 2
                index += 2
            }
        } else {
            while (index < end) {
                if (bytes[index].toInt() == 0) return index + 1
                index++
            }
        }

        return end
    }

    private fun flacPicture(raf: RandomAccessFile): ByteArray? {
        raf.seek(4)
        while (raf.filePointer + 4 <= raf.length()) {
            val header = ByteArray(4).also(raf::readFully)
            val last = header[0].toInt() and 0x80 != 0
            val type = header[0].toInt() and 0x7F
            val length = int24(header, 1)

            if (type == 6) {
                if (length > MAX_TAG_BYTES) return null
                val block = ByteArray(length).also(raf::readFully)
                var cursor = 4
                cursor += 4 + int32(block, cursor)
                cursor += 4 + int32(block, cursor)
                cursor += 16
                val dataLength = int32(block, cursor)
                cursor += 4
                if (dataLength <= 0 || cursor + dataLength > block.size) return null
                return block.copyOfRange(cursor, cursor + dataLength)
            }

            if (last) break
            raf.seek(raf.filePointer + length)
        }

        return null
    }

    private fun mp4Cover(raf: RandomAccessFile): ByteArray? =
        findAtom(raf, 0, raf.length(), listOf("moov", "udta", "meta", "ilst", "covr", "data"), 0)
            ?.let { (offset, length) ->
                if (length <= 8 || length > MAX_TAG_BYTES) return null
                raf.seek(offset + 8)
                ByteArray((length - 8).toInt()).also(raf::readFully)
            }

    private fun findAtom(
        raf: RandomAccessFile,
        from: Long,
        to: Long,
        path: List<String>,
        depth: Int
    ): Pair<Long, Long>? {
        if (path.isEmpty() || depth > MAX_ATOM_DEPTH) return null

        var position = from
        val header = ByteArray(8)

        while (position + 8 <= to) {
            raf.seek(position)
            raf.readFully(header)
            var size = int32(header, 0).toLong() and 0xFFFFFFFFL
            val type = String(header, 4, 4, Charsets.ISO_8859_1)
            var headerSize = 8L
            if (size == 1L) {
                size = raf.readLong()
                headerSize = 16L
            } else if (size == 0L) {
                size = to - position
            }

            if (size < headerSize || position + size > to) return null
            if (type == path.first()) {
                val bodyStart = position + headerSize + if (type == "meta") 4 else 0
                val bodyLength = position + size - bodyStart
                return if (path.size == 1) {
                    bodyStart to bodyLength
                } else {
                    findAtom(raf, bodyStart, position + size, path.drop(1), depth + 1)
                }
            }

            position += size
        }

        return null
    }

    private fun ByteArray.startsWith(prefix: String): Boolean =
        size >= prefix.length && prefix.indices.all { this[it].toInt().toChar() == prefix[it] }

    private fun syncSafe(bytes: ByteArray, at: Int): Int =
        (bytes[at].toInt() and 0x7F shl 21) or (bytes[at + 1].toInt() and 0x7F shl 14) or
                (bytes[at + 2].toInt() and 0x7F shl 7) or (bytes[at + 3].toInt() and 0x7F)

    private fun int32(bytes: ByteArray, at: Int): Int =
        (bytes[at].toInt() and 0xFF shl 24) or (bytes[at + 1].toInt() and 0xFF shl 16) or
                (bytes[at + 2].toInt() and 0xFF shl 8) or (bytes[at + 3].toInt() and 0xFF)

    private fun int24(bytes: ByteArray, at: Int): Int =
        (bytes[at].toInt() and 0xFF shl 16) or (bytes[at + 1].toInt() and 0xFF shl 8) or
                (bytes[at + 2].toInt() and 0xFF)
}
