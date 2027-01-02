package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.domain.model.TransferType
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class DownloadOutsideOriginalTest : DownloadDestinationFixture() {

    @Test
    fun `keeping both keeps the link on an original outside the download folder`() = runBlocking {
        val original = File(originalDir, "a.jpg").apply { writeText("original") }
        prepare(contentHash = hash, localPath = original.path)

        val outcome = executor(copy = original.path).execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertEquals(listOf("r1"), fetched)
        assertEquals("original", original.readText())
        assertTrue(saved.exists())
        assertArrayEquals(content, saved.readBytes())
        assertEquals(original.path, database.fileDao().byId("f1")!!.localPath)
    }

    @Test
    fun `replacing keeps the link on an original outside the download folder`() = runBlocking {
        val original = File(originalDir, "a.jpg").apply { writeText("original") }
        prepare(contentHash = hash, localPath = original.path, type = TransferType.REPLACE)

        val outcome = executor().execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertEquals("original", original.readText())
        assertTrue(saved.exists())
        assertArrayEquals(content, saved.readBytes())
        assertEquals(original.path, database.fileDao().byId("f1")!!.localPath)
    }

    @Test
    fun `replacing with an outside original replaces the earlier download copy`() = runBlocking {
        val original = File(originalDir, "a.jpg").apply { writeText("original") }
        val earlier = File(workDir, "a.jpg").apply { writeText("earlier") }
        prepare(contentHash = hash, localPath = original.path, type = TransferType.REPLACE)

        val outcome = executor(copy = earlier.path).execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertEquals("original", original.readText())
        assertArrayEquals(content, earlier.readBytes())
        assertFalse(saved.exists())
        assertEquals(original.path, database.fileDao().byId("f1")!!.localPath)
    }

    @Test
    fun `a failed replacement with an outside original leaves the earlier download copy`() =
        runBlocking {
            val original = File(originalDir, "a.jpg").apply { writeText("original") }
            val earlier = File(workDir, "a.jpg").apply { writeText("earlier") }
            prepare(contentHash = "other", localPath = original.path, type = TransferType.REPLACE)

            val outcome = executor(copy = earlier.path).execute(transfer())

            assertTrue(outcome is TransferOutcome.Failed)
            assertEquals("original", original.readText())
            assertEquals("earlier", earlier.readText())
            assertEquals(original.path, database.fileDao().byId("f1")!!.localPath)
        }

    @Test
    fun `keeping both with an outside original leaves the earlier download copy`() = runBlocking {
        val original = File(originalDir, "a.jpg").apply { writeText("original") }
        val earlier = File(workDir, "a.jpg").apply { writeText("earlier") }
        prepare(contentHash = hash, localPath = original.path)

        val outcome = executor(copy = earlier.path).execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertEquals("original", original.readText())
        assertEquals("earlier", earlier.readText())
        assertArrayEquals(content, saved.readBytes())
        assertEquals(original.path, database.fileDao().byId("f1")!!.localPath)
    }

    @Test
    fun `a missing original outside the download folder links to the new copy`() = runBlocking {
        val missing = File(originalDir, "a.jpg")
        prepare(contentHash = hash, localPath = missing.path)

        val outcome = executor().execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertTrue(saved.exists())
        assertArrayEquals(content, saved.readBytes())
        assertEquals(saved.path, database.fileDao().byId("f1")!!.localPath)
    }
}
