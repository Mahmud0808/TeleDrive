package com.drdisagree.teledrive.presentation.components

import kotlin.math.roundToInt
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollGeometryTest {

    private val heights = LineHeights()
    private val model = LineModel.uniform(totalItems = LINES, columns = 1)
    private val tops = (0 until LINES).runningFold(0) { top, line -> top + heightOf(line) }
    private val end = tops.last() - VIEWPORT

    @Test
    fun `the thumb moves steadily down a list of mixed heights`() {
        val positions = (0..end step STEP).map { geometryAt(it).progress }
        val moves = positions.zipWithNext { before, after -> after - before }

        assertEquals(0f, positions.first(), 0f)
        assertEquals(1f, geometryAt(end).progress, TOLERANCE)
        assertTrue("moved back by ${moves.min()}", moves.all { it > 0f })
        assertTrue("jumped by ${moves.max()}", moves.all { it < MAX_MOVE })
    }

    @Test
    fun `a drag lands where the thumb is`() = runBlocking {
        for (percent in 0..PERCENT step STEP) {
            val fraction = percent.toFloat() / PERCENT
            val (line, offset) = heights.lineAt(model, geometryAt(0).positionAt(fraction))
            var scroll = (tops[line] + offset.roundToInt()).coerceIn(0, end)

            settleAt(fraction, { geometryAt(scroll) }) { pixels ->
                scroll = (scroll + pixels.roundToInt()).coerceIn(0, end)
            }

            assertEquals(fraction, geometryAt(scroll).progress, TOLERANCE)
        }
    }

    @Test
    fun `rows of one height keep their exact pixel position`() {
        val lines = listOf(ScrollLine(1, 1, -SHORT / 2, SHORT), ScrollLine(2, 1, SHORT / 2, SHORT))
        val model = LineModel.uniform(totalItems = 4, columns = 1)
        heights.record(model, lines)

        val geometry = ScrollGeometry.of(model, heights, lines, bottom = SHORT)

        assertEquals(HALF, geometry.progress, TOLERANCE)
        assertEquals(SHORT * (1 + HALF), geometry.pixelsTo(1f), TOLERANCE)
    }

    private fun geometryAt(scroll: Int): ScrollGeometry {
        val visible = (0 until LINES)
            .filter { tops[it + 1] > scroll && tops[it] < scroll + VIEWPORT }
            .map { ScrollLine(it, 1, tops[it] - scroll, heightOf(it)) }

        heights.record(model, visible)
        return ScrollGeometry.of(model, heights, visible, VIEWPORT)
    }

    private fun heightOf(line: Int) = if (line % TALL_EVERY == 0) TALL else SHORT

    private companion object {
        const val LINES = 40
        const val TALL_EVERY = 7
        const val SHORT = 70
        const val TALL = 190
        const val VIEWPORT = 700
        const val STEP = 10
        const val PERCENT = 100
        const val HALF = 0.5f
        const val MAX_MOVE = 0.01f
        const val TOLERANCE = 0.01f
    }
}
