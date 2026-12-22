package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteEditSyncTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val telegram = harness.telegram
    private val sync = harness.newSync()

    @After
    fun tearDown() = harness.close()

    private suspend fun savedNote(): File {
        telegram.documents = listOf(document(20, harness.caption(note("old"))))
        sync.fullResync()

        val file = harness.noteStore.write("todo.md", "old text", null)
        database.fileDao().setLocalPath("n1", file.absolutePath)
        return file
    }

    private fun note(hash: String) =
        manifest("n1", "todo.md", size = 8).copy(mimeType = "text/markdown", contentHash = hash)

    @Test
    fun `an edit on another device replaces the stale local note`() = runBlocking {
        val local = savedNote()

        telegram.documents = listOf(document(21, harness.caption(note("new"))))
        sync.applyRemoteChanges(TEST_CHAT, setOf(21), setOf(20))

        val row = database.fileDao().byId("n1")!!
        assertNull(row.localPath)
        assertEquals("new", row.contentHash)
        assertEquals(21L, row.messageId)
        assertFalse(local.exists())
    }

    @Test
    fun `this device's own upload keeps the local note`() = runBlocking {
        val local = savedNote()

        telegram.documents = listOf(document(21, harness.caption(note("old"))))
        sync.applyRemoteChanges(TEST_CHAT, setOf(21), setOf(20))

        assertEquals(local.absolutePath, database.fileDao().byId("n1")!!.localPath)
        assertTrue(local.exists())
    }

    @Test
    fun `a local edit still waiting to upload is kept`() = runBlocking {
        val local = savedNote()
        database.transferDao().upsert(
            TransferEntity(
                id = "t1",
                type = TransferType.UPLOAD,
                fileId = "n1",
                displayName = "todo.md",
                localPath = null,
                chatId = null,
                messageId = null,
                remoteFileId = null,
                sizeBytes = 8,
                state = TransferState.FAILED,
                createdAt = 1,
                updatedAt = 1
            )
        )

        telegram.documents = listOf(document(21, harness.caption(note("new"))))
        sync.applyRemoteChanges(TEST_CHAT, setOf(21), setOf(20))

        assertEquals(local.absolutePath, database.fileDao().byId("n1")!!.localPath)
        assertTrue(local.exists())
    }

    @Test
    fun `local files outside the note folder are never dropped`() = runBlocking {
        telegram.documents = listOf(document(20, harness.caption(note("old"))))
        sync.fullResync()
        val own = File.createTempFile("photo", ".md").apply { writeText("mine") }
        database.fileDao().setLocalPath("n1", own.absolutePath)

        telegram.documents = listOf(document(21, harness.caption(note("new"))))
        sync.applyRemoteChanges(TEST_CHAT, setOf(21), setOf(20))

        assertEquals(own.absolutePath, database.fileDao().byId("n1")!!.localPath)
        assertTrue(own.exists())

        own.delete()
        Unit
    }
}
