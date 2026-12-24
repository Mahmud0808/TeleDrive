package com.drdisagree.teledrive.core.transfer

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeletedFolderTest {

    private val storage = Files.createTempDirectory("storage").toFile()

    @After
    fun tearDown() {
        storage.deleteRecursively()
    }

    @Test
    fun `a missing folder on the main storage was deleted`() {
        assertTrue(isInDeletedFolder(File(storage, "Trip/p.jpg"), storage))
        assertTrue(isInDeletedFolder(File(storage, "Trip/Day 1/p.jpg"), storage))
    }

    @Test
    fun `a folder that is still there was not deleted`() {
        assertFalse(isInDeletedFolder(File(storage, "p.jpg"), storage))
    }

    @Test
    fun `a folder on a disconnected drive is not taken as deleted`() {
        assertFalse(isInDeletedFolder(File("/no-such-mount/USB/Trip/p.jpg"), storage))
    }

    @Test
    fun `outside the main storage only a drive letter with a folder left counts`() {
        val hasDriveLetter = storage.toPath().root.toString() != "/"

        assertEquals(hasDriveLetter, isInDeletedFolder(File(storage, "Trip/p.jpg"), null))

        val topLevel = File(storage.toPath().root.toFile(), "no-such-folder/p.jpg")
        assertFalse(isInDeletedFolder(topLevel, null))
    }
}
