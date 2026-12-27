package com.drdisagree.teledrive.core.media

internal class SparseStore(initial: LongRange?) {

    private var ranges = listOfNotNull(initial)

    var peakBytes = 0L
        private set

    val bytes: Long
        @Synchronized get() = ranges.sumOf { it.last - it.first + 1 }

    @Synchronized
    fun add(range: LongRange, stillWanted: () -> Boolean = { true }) {
        if (!stillWanted()) return

        val touching = ranges.filter { it.first <= range.last + 1 && range.first <= it.last + 1 }
        val joined = touching + listOf(range)
        ranges = ranges - touching.toSet() + listOf(joined.minOf { it.first }..joined.maxOf { it.last })
        peakBytes = maxOf(peakBytes, bytes)
    }

    @Synchronized
    fun clear() {
        ranges = emptyList()
    }

    @Synchronized
    fun prefixFrom(offset: Long): Long = ranges.firstOrNull { offset in it }?.let { it.last + 1 - offset } ?: 0
}
