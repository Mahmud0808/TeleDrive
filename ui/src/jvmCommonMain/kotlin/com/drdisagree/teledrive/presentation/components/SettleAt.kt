package com.drdisagree.teledrive.presentation.components

import kotlin.math.abs

internal suspend fun settleAt(
    fraction: Float,
    geometry: () -> ScrollGeometry?,
    scrollBy: suspend (Float) -> Unit
) {
    var last = 0f
    var limit = Float.MAX_VALUE

    repeat(SETTLE_STEPS) {
        val wanted = geometry()?.pixelsTo(fraction) ?: return
        if (wanted * last < 0f) limit = abs(last) / 2

        last = wanted.coerceIn(-limit, limit)
        scrollBy(last)
    }
}

private const val SETTLE_STEPS = 4
