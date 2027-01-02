package com.drdisagree.teledrive.presentation.components

class ScrollGeometry(
    val model: LineModel,
    val total: Float,
    private val above: ScrollEdge,
    private val below: ScrollEdge
) {

    private val hidden = above.hidden + below.hidden

    val progress: Float = if (hidden > 0f) above.hidden / hidden else 0f

    fun positionAt(fraction: Float): Float = fraction * hidden

    fun pixelsTo(fraction: Float): Float {
        val rate = below.hidden / above.stretch + above.hidden / below.stretch
        return if (rate > 0f) (fraction - progress) * hidden * hidden / rate else 0f
    }

    companion object {
        fun of(
            model: LineModel,
            heights: LineHeights,
            lines: List<ScrollLine>,
            bottom: Int
        ): ScrollGeometry {
            val total = heights.total(model)
            val top = heights.edgeAt(model, lines, 0)
            val end = heights.edgeAt(model, lines, bottom)
            val below = ScrollEdge((total - end.hidden).coerceAtLeast(0f), end.stretch)

            return ScrollGeometry(model, total, top, below)
        }
    }
}
