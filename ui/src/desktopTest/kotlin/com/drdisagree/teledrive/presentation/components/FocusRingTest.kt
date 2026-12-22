package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class FocusRingTest {

    @get:Rule
    val rule = createComposeRule()

    private fun setContent() {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f), LocalFocusRing provides true) {
                FocusRingHost(Modifier.background(Color.Black)) {
                    Row(Modifier.padding(20.dp)) {
                        Spacer(Modifier.size(40.dp).testTag("first").focusable())
                        Spacer(Modifier.size(40.dp))
                        Spacer(Modifier.size(40.dp).testTag("second").focusable())
                    }
                }
            }
        }
    }

    private fun ringColorAt(x: Int, y: Int): Color = rule.onRoot().captureToImage().toPixelMap()[x, y]

    @Test
    fun `the ring follows focus between children`() {
        setContent()

        rule.onNodeWithTag("first").requestFocus()
        rule.waitForIdle()
        assertEquals(Color.White, ringColorAt(16, 40))
        assertNotEquals(Color.White, ringColorAt(96, 40))

        rule.onNodeWithTag("first").performKeyInput { pressKey(Key.Tab) }
        rule.waitForIdle()
        assertNotEquals(Color.White, ringColorAt(16, 40))
        assertEquals(Color.White, ringColorAt(96, 40))
    }
}
