package com.drdisagree.teledrive.core.files

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileCopyFinderTest {

    private val dir: File = Files.createTempDirectory("copies").toFile()
    private val content = byteArrayOf(1, 2, 3)
    private val hash = Hashing.sha256(content.inputStream())!!

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun `a file with the same name and content is found`() {
        File(dir, "a.jpg").writeBytes(content)

        assertEquals(File(dir, "a.jpg").absolutePath, find())
    }

    @Test
    fun `a renamed copy with the same content is found`() {
        File(dir, "a.jpg").writeBytes(byteArrayOf(9, 9, 9))
        File(dir, "a (3).jpg").writeBytes(content)

        assertEquals(File(dir, "a (3).jpg").absolutePath, find())
    }

    @Test
    fun `different content or another name is not a copy`() {
        File(dir, "a.jpg").writeBytes(byteArrayOf(9, 9, 9))
        File(dir, "b.jpg").writeBytes(content)

        assertNull(find())
    }

    @Test
    fun `a missing folder finds nothing`() {
        assertNull(FileCopyFinder.find(File(dir, "missing"), "a.jpg", 3, hash))
    }

    private fun find() = FileCopyFinder.find(dir, "a.jpg", content.size.toLong(), hash)
}
