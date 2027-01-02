package com.drdisagree.teledrive.presentation.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageWindowTest {

    private val ids = (0 until 10).map { "f$it" }

    @Test
    fun `opens around the target and grows both ways to the ends`() {
        val window = PageWindow(ids, position = 5, step = 2)

        assertEquals(listOf("f3", "f4", "f5", "f6", "f7"), window.initial)
        assertEquals(listOf("f8", "f9"), window.after())
        assertFalse(window.hasAfter)

        assertEquals(listOf("f1", "f2"), window.before())
        assertTrue(window.hasBefore)
        assertEquals(listOf("f0"), window.before())
        assertFalse(window.hasBefore)
    }

    @Test
    fun `pages far from the open one are let go and can load again`() {
        val window = PageWindow(ids, position = 5, step = 2)
        window.after()

        assertTrue(window.keepAround("f8", radius = 2))
        assertFalse(window.covers("f5"))
        assertTrue(window.covers("f6"))
        assertTrue(window.covers("f9"))

        assertFalse(window.keepAround("f8", radius = 2))
        assertEquals(listOf("f4", "f5"), window.before())
    }

    @Test
    fun `a target near the start opens without a gap`() {
        val window = PageWindow(ids, position = 0, step = 3)

        assertEquals(listOf("f0", "f1", "f2", "f3"), window.initial)
        assertFalse(window.hasBefore)
        assertTrue(window.hasAfter)
    }

    @Test
    fun `recenters around a distant target and returns null when missing`() {
        val window = PageWindow(ids, position = 0, step = 1)
        val recentered = window.recenteredAt("f8")!!

        assertEquals(listOf("f7", "f8", "f9"), recentered.initial)
        assertTrue(recentered.hasBefore)
        assertFalse(recentered.hasAfter)
        assertNull(window.recenteredAt("missing"))
    }
}
