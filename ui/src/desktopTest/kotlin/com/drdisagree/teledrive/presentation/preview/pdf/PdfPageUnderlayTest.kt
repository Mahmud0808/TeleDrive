package com.drdisagree.teledrive.presentation.preview.pdf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import org.junit.Assert.assertEquals
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class PdfPageUnderlayTest {

    @get:Rule
    val rule = createComposeRule()

    private val pdf = TestPdf.write(List(6) { "Page $it" })

    private fun show(width: Int = 300, height: Int = 500) {
        rule.setContent {
            Box(Modifier.size(width.dp, height.dp).background(Color.Black)) {
                PdfViewer(path = pdf.absolutePath) { BasicText("fallback") }
            }
        }

        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Search in document") }
        Thread.sleep(500)
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
    }

    private fun frames(count: Int, check: (PixelMap) -> Unit) {
        repeat(count) {
            rule.mainClock.advanceTimeByFrame()
            Thread.sleep(15)
            check(rule.onRoot().captureToImage().toPixelMap())
        }
    }

    @Test
    fun `zooming never darkens the page`() {
        show()
        rule.mainClock.autoAdvance = false

        rule.onRoot().performTouchInput { doubleClick(center) }

        var darkest = 1f
        frames(120) { map -> darkest = minOf(darkest, map[map.width / 2, map.height / 2].red) }

        assertTrue("page centre darkened to $darkest", darkest > 0.95f)
    }

    @Test
    fun `gaps between pages stay clear while scrolling`() {
        show()
        rule.mainClock.autoAdvance = false

        repeat(8) {
            rule.onRoot().performMouseInput { moveTo(center); scroll(60f) }
            frames(4) { map ->
                val x = map.width / 2
                val gaps = mutableListOf<Int>()
                var run = 0
                var seenWhite = false

                for (y in 0 until map.height) {
                    if (map[x, y].red > 0.9f) {
                        if (seenWhite && run > 0) gaps += run
                        seenWhite = true
                        run = 0
                    } else if (seenWhite) {
                        run++
                    }
                }

                assertTrue("gaps $gaps", gaps.all { it in 7..9 })
            }
        }
    }

    @Test
    fun `a fitted page stays inside a wide window with no white beside it`() {
        show(width = 700, height = 300)

        val map = rule.onRoot().captureToImage().toPixelMap()
        val y = map.height / 2

        assertTrue(map[map.width / 2, y].red > 0.9f)
        assertTrue(map[20, y].red < 0.1f)
        assertTrue(map[map.width - 20, y].red < 0.1f)
    }

    @Test
    fun `showing the bar while zoomed does not push the page down`() {
        var top by mutableStateOf(0.dp)

        rule.setContent {
            Box(Modifier.size(300.dp, 500.dp).background(Color.Black)) {
                PdfViewer(path = pdf.absolutePath, contentPadding = PaddingValues(top = top)) { BasicText("fallback") }
            }
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Search in document") }

        rule.onRoot().performMouseInput { moveTo(center); scroll(330f) }
        rule.onRoot().performTouchInput { doubleClick(center) }
        rule.mainClock.advanceTimeBy(3_000)
        rule.waitForIdle()

        val before = firstGap()
        top = 72.dp
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()

        assertEquals(before, firstGap())
    }

    private fun firstGap(): Int {
        val map = rule.onRoot().captureToImage().toPixelMap()
        val x = map.width / 2
        return (0 until map.height).first { map[x, it].red < 0.1f }
    }
}
