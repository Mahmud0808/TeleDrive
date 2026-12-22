package com.drdisagree.teledrive.presentation.common

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MarkdownTextTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `renders blocks and opens links through the callback`() {
        val opened = mutableListOf<String>()
        rule.setContent {
            MarkdownText(
                text = "# Title\n\n- first item\n\n" +
                    "| Name | Size |\n|---|---|\n| a.txt | 12 KB |\n\n" +
                    "[Site](https://example.com)",
                onOpenUrl = { opened += it }
            )
        }

        fun exists(text: String) =
            rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

        rule.waitUntil(5_000) { exists("Title") }
        assertTrue(exists("first item"))
        assertTrue(exists("a.txt"))

        rule.onNodeWithText("Site", substring = true).performClick()
        rule.waitForIdle()
        assertEquals(listOf("https://example.com"), opened)
    }
}
