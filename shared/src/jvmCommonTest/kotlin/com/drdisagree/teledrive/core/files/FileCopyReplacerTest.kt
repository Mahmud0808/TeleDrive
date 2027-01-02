package com.drdisagree.teledrive.core.files

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileCopyReplacerTest {

    private val dir: File = Files.createTempDirectory("replace").toFile()
    private val root = File(dir, "TeleDrive").apply { mkdirs() }
    private val old = byteArrayOf(1, 1, 1)
    private val fresh = byteArrayOf(2, 2, 2)
    private val other = byteArrayOf(9, 9, 9)

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun `the new copy takes the name of the old one`() {
        val previous = file(root, "a.jpg", old)
        val saved = file(root, "a (1).jpg", fresh)

        assertEquals(previous.path, replace(previous, saved))
        assertArrayEquals(fresh, previous.readBytes())
        assertFalse(saved.exists())
    }

    @Test
    fun `an original outside the download folder stays`() {
        val original = file(File(dir, "DCIM"), "a.jpg", old)
        val saved = file(root, "a.jpg", fresh)

        assertEquals(saved.path, replace(original, saved))
        assertArrayEquals(old, original.readBytes())
        assertArrayEquals(fresh, saved.readBytes())
    }

    @Test
    fun `a path that only looks inside the download folder is outside`() {
        val sibling = file(File(dir, "TeleDrive2"), "a.jpg", old)
        val parent = file(dir, "a.jpg", old)
        val saved = file(root, "a.jpg", fresh)

        replace(sibling, saved)
        replace(File(root, "../a.jpg"), saved)

        assertTrue(sibling.exists() && parent.exists())
    }

    @Test
    fun `other files keep their names`() {
        val unrelated = file(root, "a.jpg", other)
        val previous = file(root, "a (1).jpg", old)
        val saved = file(root, "a (2).jpg", fresh)

        assertEquals(previous.path, replace(previous, saved))
        assertArrayEquals(other, unrelated.readBytes())
        assertArrayEquals(fresh, previous.readBytes())
    }

    @Test
    fun `a file renamed in the drive is saved under its new name`() {
        val previous = file(root, "old name.jpg", old)
        val saved = file(root, "a.jpg", fresh)

        assertEquals(saved.path, replace(previous, saved))
        assertFalse(previous.exists())
        assertTrue(saved.exists())
    }

    @Test
    fun `a copy in another drive folder is replaced too`() {
        val previous = file(File(root, "Old"), "a.jpg", old)
        val saved = file(File(root, "New"), "a.jpg", fresh)

        assertEquals(saved.path, replace(previous, saved))
        assertFalse(previous.exists())
    }

    @Test
    fun `nothing is deleted when the new copy is missing`() {
        val previous = file(root, "a.jpg", old)
        val missing = File(root, "a (1).jpg")

        assertEquals(missing.path, replace(previous, missing))
        assertTrue(previous.exists())
    }

    @Test
    fun `the same file is left alone`() {
        val previous = file(root, "a.jpg", old)

        assertEquals(previous.path, replace(previous, previous))
        assertTrue(previous.exists())
    }

    private fun replace(previous: File, saved: File) =
        FileCopyReplacer.replace(root, previous.path, saved.path, "a.jpg")

    private fun file(directory: File, name: String, content: ByteArray) =
        File(directory.apply { mkdirs() }, name).apply { writeBytes(content) }
}
