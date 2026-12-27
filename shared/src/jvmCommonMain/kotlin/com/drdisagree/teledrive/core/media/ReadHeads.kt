package com.drdisagree.teledrive.core.media

import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

internal class ReadHeads {

    private val heads = ArrayDeque<ReadHead>()

    fun moveTo(position: Long, count: Long) {
        val head = heads.firstOrNull { abs(position - it.next) <= SAME_HEAD_BYTES } ?: ReadHead(position)
        head.next = position + count
        head.lastUse = TimeSource.Monotonic.markNow()

        heads.remove(head)
        heads.addFirst(head)
        if (heads.size > MAX_HEADS) heads.removeLast()
    }

    fun nextWindow(): Long {
        val head = heads.firstOrNull() ?: return ReadHead.START_WINDOW_BYTES
        val window = minOf(head.window, if (isSplit()) SPLIT_WINDOW_BYTES else RangeDownload.READ_AHEAD_BYTES)
        head.window = minOf(window * 2, RangeDownload.READ_AHEAD_BYTES)

        return window
    }

    private fun isSplit() = heads.drop(1).any { it.lastUse.elapsedNow() < SPLIT_MEMORY }

    private companion object {
        const val MAX_HEADS = 4
        const val SAME_HEAD_BYTES = 2L * 1024 * 1024
        const val SPLIT_WINDOW_BYTES = 8L * 1024 * 1024
        val SPLIT_MEMORY = 5.seconds
    }
}
