package com.drdisagree.teledrive.presentation.preview

internal class PageWindow(private val ids: List<String>, position: Int, private val step: Int) {

    private var start = (position - step).coerceAtLeast(0)
    private var end = (position + step + 1).coerceAtMost(ids.size)

    val initial: List<String> = ids.subList(start, end)

    val hasAfter: Boolean get() = end < ids.size

    val hasBefore: Boolean get() = start > 0

    fun after(): List<String> {
        val next = (end + step).coerceAtMost(ids.size)
        return ids.subList(end, next).also { end = next }
    }

    fun before(): List<String> {
        val previous = (start - step).coerceAtLeast(0)
        return ids.subList(previous, start).also { start = previous }
    }
}
