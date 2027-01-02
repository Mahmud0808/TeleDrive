package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.model.UserPreferences
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class DownloadDestinationTest : DownloadDestinationFixture() {

    @Test
    fun `an identical copy already on disk completes without downloading`() = runBlocking {
        prepare(contentHash = hash, localPath = File(workDir, "gone.jpg").path)

        val outcome = executor(copy = "/downloads/a (1).jpg").execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertTrue(fetched.isEmpty())
        assertEquals("/downloads/a (1).jpg", database.fileDao().byId("f1")!!.localPath)
        assertEquals(TransferState.COMPLETED, transfer().state)
    }

    @Test
    fun `without a known hash the file is downloaded again`() = runBlocking {
        prepare(contentHash = null)

        executor(copy = "/downloads/a.jpg").execute(transfer())

        assertEquals(listOf("r1"), fetched)
        assertEquals(saved.absolutePath, database.fileDao().byId("f1")!!.localPath)
    }

    @Test
    fun `keeping both downloads next to the copy already on the device`() = runBlocking {
        val previous = File(workDir, "a.jpg").apply { writeBytes(content) }
        prepare(contentHash = hash, localPath = previous.path)

        val outcome = executor(copy = previous.path).execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertEquals(listOf("r1"), fetched)
        assertTrue(previous.exists())
        assertEquals(saved.path, database.fileDao().byId("f1")!!.localPath)
    }

    @Test
    fun `replacing leaves one fresh copy under the old name`() = runBlocking {
        val previous = File(workDir, "a.jpg").apply { writeBytes(byteArrayOf(9, 9, 9)) }
        prepare(contentHash = hash, localPath = previous.path, type = TransferType.REPLACE)

        val outcome = executor().execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertArrayEquals(content, previous.readBytes())
        assertFalse(saved.exists())
        assertEquals(previous.path, database.fileDao().byId("f1")!!.localPath)
        assertEquals(TransferState.COMPLETED, transfer().state)
    }

    @Test
    fun `a replacement that fails its check keeps the old copy`() = runBlocking {
        val previous = File(workDir, "a.jpg").apply { writeBytes(content) }
        prepare(contentHash = "other", localPath = previous.path, type = TransferType.REPLACE)

        val outcome = executor().execute(transfer())

        assertTrue(outcome is TransferOutcome.Failed)
        assertArrayEquals(content, previous.readBytes())
        assertEquals(previous.path, database.fileDao().byId("f1")!!.localPath)
    }

    @Test
    fun `downloads keep the drive folder by default`() = runBlocking {
        prepare(contentHash = null)

        executor().execute(transfer())

        assertEquals(listOf<String?>("Work"), writtenTo)
    }

    @Test
    fun `downloads go straight to the download folder when the structure is off`() = runBlocking {
        prepare(contentHash = null)

        executor(prefs = UserPreferences(keepFolderStructure = false)).execute(transfer())

        assertEquals(listOf<String?>(null), writtenTo)
    }
}
