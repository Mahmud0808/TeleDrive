package com.drdisagree.teledrive.core.transfer

import java.io.EOFException
import java.io.File
import java.io.InputStream

internal class RangeInputStream(
    private val delegate: InputStream,
    private val limit: Long
) : InputStream() {

    private var read = 0L

    val isExhausted: Boolean get() = read >= limit

    override fun read(): Int {
        if (read >= limit) return -1
        val value = delegate.read()
        if (value != -1) read++
        return value
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (read >= limit) return -1
        val allowed = minOf(length.toLong(), limit - read).toInt()
        val count = delegate.read(buffer, offset, allowed)
        if (count > 0) read += count
        return count
    }

    override fun available(): Int = minOf(delegate.available().toLong(), limit - read).toInt()
}

internal fun File.readRange(offset: Long, size: Long, consume: (InputStream) -> Unit) {
    inputStream().use { input ->
        var remaining = offset
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                if (input.read() == -1) throw EOFException("Source ended before the range")
                remaining--
            }
        }

        val ranged = RangeInputStream(input, size)
        consume(ranged)
        if (!ranged.isExhausted) throw EOFException("Source ended inside the range")
    }
}
