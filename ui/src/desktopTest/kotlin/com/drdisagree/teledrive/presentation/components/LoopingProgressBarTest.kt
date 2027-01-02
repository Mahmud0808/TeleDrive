package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoopingProgressBarTest {

    @get:Rule
    val rule = createComposeRule()

    private fun setContent() {
        rule.mainClock.autoAdvance = false

        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                MaterialTheme(lightColorScheme(primary = Color.Red, secondaryContainer = Color.White)) {
                    LazyColumn(Modifier.size(WIDTH.dp, 200.dp).testTag(LIST)) {
                        item { LoopingProgressBar(Modifier.fillMaxWidth().testTag(BAR)) }
                        items(ROWS) { Spacer(Modifier.fillMaxWidth().height(100.dp)) }
                    }
                }
            }
        }
    }

    private fun scrollTo(index: Int) {
        rule.onNodeWithTag(LIST).performScrollToIndex(index)
        rule.mainClock.advanceTimeBy(FRAME_GAP_MS)
    }

    private fun filledWidth(): Int {
        rule.mainClock.advanceTimeBy(FRAME_GAP_MS)
        val pixels = rule.onNodeWithTag(BAR).captureToImage().toPixelMap()

        return (0 until pixels.width).count { x ->
            (0 until pixels.height).any { y -> pixels[x, y] == Color.Red }
        }
    }

    private fun isMoving(): Boolean {
        val widths = List(FRAMES) { filledWidth() }
        return widths.max() - widths.min() > MIN_TRAVEL
    }

    @Test
    fun `the bar keeps moving after it is scrolled away and back`() {
        setContent()
        assertTrue(isMoving())

        repeat(SCROLLS) {
            scrollTo(ROWS)
            scrollTo(0)
            assertTrue(isMoving())
        }
    }

    private companion object {
        const val LIST = "list"
        const val BAR = "bar"
        const val WIDTH = 400
        const val MIN_TRAVEL = 100
        const val ROWS = 30
        const val FRAMES = 12
        const val FRAME_GAP_MS = 150L
        const val SCROLLS = 3
    }
}
