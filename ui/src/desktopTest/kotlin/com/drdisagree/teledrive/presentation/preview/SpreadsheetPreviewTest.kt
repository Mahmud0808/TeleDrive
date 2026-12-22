package com.drdisagree.teledrive.presentation.preview

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.preview.document.SheetContent
import com.drdisagree.teledrive.presentation.preview.pdf.onAllNodesWithTextExists
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class SpreadsheetPreviewTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `shows column letters, row numbers and ragged rows`() {
        val sheet = SheetContent("data", listOf(listOf("name", "age", "city"), listOf("Ann", "31"), listOf("Bob")))
        rule.setContent { SpreadsheetPreview(listOf(sheet), PaddingValues(), Modifier.size(600.dp, 400.dp)) }
        rule.waitForIdle()

        listOf("A", "B", "C", "1", "2", "3", "name", "city", "Ann", "31", "Bob").forEach {
            assertTrue(it, rule.onAllNodesWithTextExists(it))
        }
    }

    @Test
    fun `composes only visible rows and scrolls to later ones`() {
        val rows = List(5000) { listOf("r${it}c0", "r${it}c1") }

        rule.setContent {
            SpreadsheetPreview(
                listOf(SheetContent("big", rows)),
                PaddingValues(),
                Modifier.size(600.dp, 400.dp).testTag("sheet")
            )
        }
        rule.waitForIdle()

        assertTrue(rule.onAllNodesWithTextExists("r0c0"))
        assertFalse(rule.onAllNodesWithTextExists("r4999c0"))

        rule.onNodeWithTag("sheet").performMouseInput { scroll(400f) }
        rule.waitForIdle()
        assertFalse(rule.onAllNodesWithTextExists("r0c0"))
    }

    @Test
    fun `tells when the sheet was cut short`() {
        val sheet = SheetContent("data", listOf(listOf("a")), truncated = true)
        rule.setContent { SpreadsheetPreview(listOf(sheet), PaddingValues(), Modifier.size(600.dp, 400.dp)) }
        rule.waitForIdle()

        assertTrue(rule.onAllNodesWithTextExists("Only the first part of this document is shown"))
    }

    @Test
    fun `switches between sheets`() {
        val sheets = listOf(SheetContent("one", listOf(listOf("first"))), SheetContent("two", listOf(listOf("second"))))
        rule.setContent { SpreadsheetPreview(sheets, PaddingValues(), Modifier.size(600.dp, 400.dp)) }
        rule.waitForIdle()

        assertTrue(rule.onAllNodesWithTextExists("first"))
        assertFalse(rule.onAllNodesWithTextExists("second"))
    }
}
