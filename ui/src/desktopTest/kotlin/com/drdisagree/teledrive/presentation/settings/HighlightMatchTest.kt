package com.drdisagree.teledrive.presentation.settings

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlightMatchTest {

    @Test
    fun `the matching part is marked in any case`() {
        val marked = highlightMatch("Pure black", " BLACK ", Color.Red)

        assertEquals("Pure black", marked.text)
        assertEquals(listOf("black"), marked.spanStyles.map { marked.text.substring(it.start, it.end) })
    }

    @Test
    fun `text without a match stays plain`() {
        assertTrue(highlightMatch("Pure black", "wifi", Color.Red).spanStyles.isEmpty())
        assertTrue(highlightMatch("Pure black", "", Color.Red).spanStyles.isEmpty())
    }
}
