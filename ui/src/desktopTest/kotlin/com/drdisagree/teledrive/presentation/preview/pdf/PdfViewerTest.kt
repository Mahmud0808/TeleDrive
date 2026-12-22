package com.drdisagree.teledrive.presentation.preview.pdf

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import io.github.yuroyami.kitepdf.PdfDocument
import io.github.yuroyami.kitepdf.core.KiteSearchOptions
import io.github.yuroyami.kitepdf.text.search
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class PdfViewerTest {

    @get:Rule
    val rule = createComposeRule()

    private val pdf = TestPdf.write(listOf("Hello invoice one", "Second page", "Another invoice here"))

    @Test
    fun `opens a pdf and finds text on the right pages`() {
        OpenedPdf.open(pdf).use { opened ->
            assertEquals(3, opened.document.pageCount)
            val hits = (opened.document as PdfDocument).search("invoice", KiteSearchOptions()).toList()
            assertEquals(listOf(0, 2), hits.map { it.pageIndex })
        }
    }

    @Test
    fun `a broken file fails to open`() {
        val broken = File.createTempFile("broken", ".pdf").apply {
            writeText("not a pdf")
            deleteOnExit()
        }

        assertTrue(runCatching { OpenedPdf.open(broken) }.isFailure)
    }

    @Test
    fun `a broken file shows the fallback`() {
        val broken = File.createTempFile("broken", ".pdf").apply {
            writeText("not a pdf")
            deleteOnExit()
        }

        rule.setContent { PdfViewer(path = broken.absolutePath) { BasicText("fallback") } }
        rule.waitUntil(5_000) { rule.onAllNodesWithTextExists("fallback") }
    }

    @Test
    fun `search steps through matches`() {
        rule.setContent { PdfViewer(path = pdf.absolutePath) { BasicText("fallback") } }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Search in document") }

        rule.onNodeWithContentDescription("Search in document").performClick()
        rule.onNodeWithText("Search in document").performTextInput("invoice")
        rule.waitUntil(5_000) { rule.onAllNodesWithTextExists("1 of 2") }

        rule.onNodeWithContentDescription("Next match").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTextExists("2 of 2") }
        rule.onNodeWithContentDescription("Next match").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTextExists("1 of 2") }
    }

    @Test
    fun `search reports no matches`() {
        rule.setContent { PdfViewer(path = pdf.absolutePath) { BasicText("fallback") } }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Search in document") }

        rule.onNodeWithContentDescription("Search in document").performClick()
        rule.onNodeWithText("Search in document").performTextInput("zebra")
        rule.waitUntil(5_000) { rule.onAllNodesWithTextExists("No matches") }
    }

    @Test
    fun `full screen button and keys toggle`() {
        var fullscreen by mutableStateOf(false)
        var toggles by mutableIntStateOf(0)

        rule.setContent {
            PdfViewer(
                path = pdf.absolutePath,
                modifier = Modifier.testTag(VIEWER),
                fullscreen = fullscreen,
                onToggleFullscreen = {
                    toggles++
                    fullscreen = !fullscreen
                }
            ) { BasicText("fallback") }
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Full screen") }

        rule.onNodeWithContentDescription("Full screen").performClick()
        rule.waitForIdle()
        assertEquals(1, toggles)
        assertTrue(rule.onAllNodesWithContentDescriptionExists("Exit full screen"))

        rule.onNodeWithTag(VIEWER).performClick()
        rule.onNodeWithTag(VIEWER).performKeyInput { pressKey(Key.Escape) }
        rule.waitForIdle()
        assertEquals(2, toggles)

        rule.onNodeWithTag(VIEWER).performKeyInput { pressKey(Key.Escape) }
        rule.waitForIdle()
        assertEquals(2, toggles)

        rule.onNodeWithTag(VIEWER).performKeyInput { pressKey(Key.F) }
        rule.waitForIdle()
        assertEquals(3, toggles)
    }

    @Test
    fun `typing f in search does not toggle full screen`() {
        var toggles by mutableIntStateOf(0)

        rule.setContent {
            PdfViewer(
                path = pdf.absolutePath,
                fullscreen = false,
                onToggleFullscreen = { toggles++ }
            ) { BasicText("fallback") }
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Search in document") }

        rule.onNodeWithContentDescription("Search in document").performClick()
        rule.onNodeWithText("Search in document").performKeyInput { pressKey(Key.F) }
        rule.waitForIdle()
        assertEquals(0, toggles)
    }

    @Test
    fun `hidden controls hide the buttons and taps reach the caller`() {
        var taps by mutableIntStateOf(0)
        var controlsVisible by mutableStateOf(true)

        rule.setContent {
            PdfViewer(
                path = pdf.absolutePath,
                modifier = Modifier.testTag(VIEWER),
                controlsVisible = controlsVisible,
                onTap = { taps++ },
                fullscreen = false
            ) { BasicText("fallback") }
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Full screen") }

        controlsVisible = false
        rule.waitForIdle()
        assertTrue(!rule.onAllNodesWithContentDescriptionExists("Search in document"))
        assertTrue(!rule.onAllNodesWithContentDescriptionExists("Full screen"))

        rule.onNodeWithTag(VIEWER).performClick()
        rule.waitUntil(5_000) { taps == 1 }
    }

    @Test
    fun `no full screen button without a controller`() {
        rule.setContent { PdfViewer(path = pdf.absolutePath) { BasicText("fallback") } }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Search in document") }
        assertTrue(!rule.onAllNodesWithContentDescriptionExists("Full screen"))
    }

    @Test
    fun `page number shows while scrolling then fades`() {
        val long = TestPdf.write(List(6) { "Page $it" })

        rule.setContent {
            PdfViewer(path = long.absolutePath, modifier = Modifier.testTag(VIEWER)) { BasicText("fallback") }
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescriptionExists("Search in document") }
        rule.mainClock.advanceTimeBy(2_000)
        assertTrue(!rule.onAllNodesWithTextExists("1 / 6"))

        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag(VIEWER).performMouseInput { moveTo(center); scroll(120f) }
        repeat(10) { rule.mainClock.advanceTimeByFrame() }
        assertTrue(rule.onAllNodesWithTextMatchesExists(Regex("\\d / 6")))

        rule.mainClock.advanceTimeBy(3_000)
        rule.waitForIdle()
        assertTrue(!rule.onAllNodesWithTextMatchesExists(Regex("\\d / 6")))
    }

    @Test
    fun `an epub opens as a book`() {
        val book = TestEpub.write(listOf("First chapter text", "Second chapter text"))
        OpenedPdf.open(book).use { opened -> assertTrue(opened.document.pageCount >= 2) }

        rule.setContent { PdfViewer(path = book.absolutePath) { BasicText("fallback") } }
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTextMatchesExists(Regex("Page 1.*")) ||
                rule.onAllNodesWithContentDescriptionMatchesExists(Regex("Page 1.*"))
        }

        assertTrue(!rule.onAllNodesWithTextExists("fallback"))
        assertTrue(!rule.onAllNodesWithContentDescriptionExists("Search in document"))
    }

    private companion object {
        const val VIEWER = "viewer"
    }
}
