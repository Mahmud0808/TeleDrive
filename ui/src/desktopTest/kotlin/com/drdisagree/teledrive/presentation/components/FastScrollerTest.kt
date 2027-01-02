package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import kotlin.math.abs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class FastScrollerTest {

    @get:Rule
    val rule = createComposeRule()

    private val state = LazyListState()

    @Before
    fun setContent() {
        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(1f),
                LocalPlatformCapabilities provides FakeCapabilities
            ) {
                MaterialTheme(lightColorScheme(primary = Color.Red, onSurfaceVariant = Color.Red)) {
                    Box(Modifier.size(WIDTH.dp, HEIGHT.dp)) {
                        LazyColumn(state = state) {
                            items(ROWS) { row ->
                                Spacer(Modifier.fillMaxWidth().height(heightOf(row).dp))
                            }
                        }

                        FastScroller(state, modifier = Modifier.align(Alignment.TopEnd).testTag(SCROLLER))
                    }
                }
            }
        }
    }

    private fun heightOf(row: Int) = if (row % TALL_EVERY == 0) TALL else SHORT

    private fun press(y: Float) = rule.onNodeWithTag(SCROLLER).performTouchInput { down(Offset(1f, y)) }

    private fun moveTo(y: Float) {
        rule.onNodeWithTag(SCROLLER).performTouchInput { moveTo(Offset(1f, y)) }
        rule.waitForIdle()
    }

    private fun release() {
        rule.onNodeWithTag(SCROLLER).performTouchInput { up() }
        rule.waitForIdle()
    }

    private fun thumbTop(): Int {
        val pixels = rule.onNodeWithTag(SCROLLER).captureToImage().toPixelMap()
        val empty = pixels[0, 0]

        return (0 until pixels.height).first { y ->
            (0 until pixels.width).any { x -> pixels[x, y] != empty }
        }
    }

    private fun place() = state.firstVisibleItemIndex * TALL + state.firstVisibleItemScrollOffset

    @Test
    fun `dragging down never scrolls the list back up`() {
        press(START)
        val places = (START.toInt()..HEIGHT step STEP).map { y ->
            moveTo(y.toFloat())
            place()
        }

        assertTrue(places.zipWithNext().all { (before, after) -> after >= before })
        assertFalse(state.canScrollForward)
        release()
    }

    @Test
    fun `the thumb stays put when it is let go`() {
        for (y in listOf(HIGH, MIDDLE, LOW)) {
            press(START)
            moveTo(START + STEP * 2)
            moveTo(y.toFloat())
            val held = thumbTop()
            release()

            assertTrue("moved from $held to ${thumbTop()}", abs(thumbTop() - held) <= SLACK)
        }
    }

    private object FakeCapabilities : PlatformCapabilities {
        override val supportsAutoBackup = false
        override val supportsBackupConditions = false
        override val supportsNotificationSettings = false
        override val detectsMeteredNetworks = false
        override val supportsBackgroundPlayback = false
        override val supportsStartWithComputer = false
        override val requiresPermissions = false
        override val supportsPullToRefresh = false
        override val supportsAppLock = false
        override val usesRemoteControl = false
        override val supportsScreenCaptureBlocking = false
        override val supportsDynamicColor = false
        override val usesPointerSelection = true
    }

    private companion object {
        const val SCROLLER = "scroller"
        const val WIDTH = 300
        const val HEIGHT = 600
        const val ROWS = 40
        const val TALL_EVERY = 7
        const val SHORT = 70
        const val TALL = 190
        const val START = 40f
        const val HIGH = 150
        const val MIDDLE = 300
        const val LOW = 400
        const val STEP = 15
        const val SLACK = 6
    }
}
