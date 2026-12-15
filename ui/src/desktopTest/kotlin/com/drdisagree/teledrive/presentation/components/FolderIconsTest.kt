package com.drdisagree.teledrive.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderIconsTest {

    @Test
    fun `icon keys are unique`() {
        val keys = FolderIcons.icons.map { it.first }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `existing keys keep their icons`() {
        assertEquals(0 to null, FolderIcons.indicesOf("folder"))
        assertEquals(15 to 3, FolderIcons.indicesOf("lock:3"))
    }

    @Test
    fun `new icons round trip with a colour`() {
        val book = FolderIcons.icons.indexOfFirst { it.first == "book" }
        val key = FolderIcons.keyOf(book, 2)
        assertEquals("book:2", key)
        assertEquals(book to 2, FolderIcons.indicesOf(key))
    }
}
