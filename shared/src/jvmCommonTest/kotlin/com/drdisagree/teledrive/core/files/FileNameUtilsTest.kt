package com.drdisagree.teledrive.core.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNameUtilsTest {

    @Test
    fun `sanitize strips invalid characters`() {
        assertEquals("a_b_c_.jpg", FileNameUtils.sanitize("a/b\\c?.jpg"))
    }

    @Test
    fun `fit bytes keeps short names`() {
        assertEquals("photo.jpg", FileNameUtils.fitBytes("photo.jpg", 255))
    }

    @Test
    fun `fit bytes trims the base and keeps the extension`() {
        val result = FileNameUtils.fitBytes("a".repeat(300) + ".jpg", 100)

        assertEquals("a".repeat(96) + ".jpg", result)
    }

    @Test
    fun `fit bytes counts multibyte characters and never splits them`() {
        val emoji = String(Character.toChars(0x1F600))
        val result = FileNameUtils.fitBytes(emoji.repeat(100) + ".png", 30)

        assertEquals(emoji.repeat(6) + ".png", result)
        assertTrue(result.encodeToByteArray().size <= 30)
    }

    @Test
    fun `sanitize of blank yields placeholder`() {
        assertEquals("unnamed", FileNameUtils.sanitize("   "))
    }

    @Test
    fun `unique name appends counter before extension`() {
        val existing = setOf("photo.jpg", "photo (1).jpg")
        val result = FileNameUtils.uniqueName("photo.jpg") { it in existing }

        assertEquals("photo (2).jpg", result)
    }

    @Test
    fun `unique name without extension`() {
        val existing = setOf("notes")

        assertEquals("notes (1)", FileNameUtils.uniqueName("notes") { it in existing })
    }

    @Test
    fun `numbered copies of a name are recognised`() {
        assertTrue(FileNameUtils.isCopyOf("photo.jpg", "photo.jpg"))
        assertTrue(FileNameUtils.isCopyOf("photo (12).jpg", "photo.jpg"))
        assertTrue(FileNameUtils.isCopyOf("notes (1)", "notes"))
        assertFalse(FileNameUtils.isCopyOf("photo (a).jpg", "photo.jpg"))
        assertFalse(FileNameUtils.isCopyOf("photo ().jpg", "photo.jpg"))
        assertFalse(FileNameUtils.isCopyOf("photo (1).png", "photo.jpg"))
        assertFalse(FileNameUtils.isCopyOf("photos (1).jpg", "photo.jpg"))
    }

    @Test
    fun `unique name returns original when free`() {
        assertEquals("free.txt", FileNameUtils.uniqueName("free.txt") { false })
    }

    @Test
    fun `extension and base name helpers`() {
        assertEquals("jpg", FileNameUtils.extensionOf("a.b.jpg"))
        assertEquals("a.b", FileNameUtils.baseNameOf("a.b.jpg"))
        assertEquals("", FileNameUtils.extensionOf("noext"))
    }
}
