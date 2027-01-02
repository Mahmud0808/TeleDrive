package com.drdisagree.teledrive.presentation.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewMediaQueueTest {

    private val queue = PreviewMediaQueue(listOf("v1", "a2", "v3"))

    @Test
    fun `finds previous and next ids and stops at the ends`() {
        assertTrue(queue.hasMultiple)

        assertNull(queue.previousId("v1"))
        assertEquals("a2", queue.nextId("v1"))

        assertEquals("v1", queue.previousId("a2"))
        assertEquals("v3", queue.nextId("a2"))

        assertEquals("a2", queue.previousId("v3"))
        assertNull(queue.nextId("v3"))
    }

    @Test
    fun `hides navigation when fewer than two media files exist`() {
        val empty = PreviewMediaQueue()
        assertFalse(empty.hasMultiple)
        assertNull(empty.previousId("v1"))
        assertNull(empty.nextId("v1"))

        val single = PreviewMediaQueue(listOf("v1"))
        assertFalse(single.hasMultiple)
        assertNull(single.previousId("v1"))
        assertNull(single.nextId("v1"))
    }

    @Test
    fun `removing a file updates neighbors and multiple flag`() {
        val withoutMiddle = queue.without("a2")
        assertTrue(withoutMiddle.hasMultiple)
        assertEquals("v3", withoutMiddle.nextId("v1"))
        assertEquals("v1", withoutMiddle.previousId("v3"))

        val sole = withoutMiddle.without("v3")
        assertFalse(sole.hasMultiple)
        assertNull(sole.nextId("v1"))

        val unchanged = queue.without("missing")
        assertEquals(queue, unchanged)
    }

    @Test
    fun `unknown id has no previous or next`() {
        assertNull(queue.previousId("photo"))
        assertNull(queue.nextId("photo"))
    }
}
