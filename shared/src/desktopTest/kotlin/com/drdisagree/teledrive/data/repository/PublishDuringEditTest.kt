package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.publish.PublishOutboxDrainer
import com.drdisagree.teledrive.data.local.NameSortKey
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PublishDuringEditTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val files = database.fileDao()
    private val folders = database.folderDao()
    private val telegram = harness.telegram

    @After
    fun tearDown() = harness.close()

    @Test
    fun `a rename made while the caption is being written is published too`() = runBlocking {
        telegram.documents = listOf(document(20, harness.caption(manifest("f1", "a.jpg"))))
        harness.newSync().fullResync()

        files.rename("f1", "b.jpg", NameSortKey.of("b.jpg"), 5_000)
        files.markPendingPublish(listOf("f1"))

        telegram.onEditCaption = {
            telegram.onEditCaption = {}
            files.rename("f1", "c.jpg", NameSortKey.of("c.jpg"), 6_000)
        }

        drainer().drain(isStopped = { false })

        assertFalse(files.byId("f1")!!.pendingPublish)
        assertEquals("c.jpg", harness.codec.decode(telegram.editedCaptions.getValue(20L), TEST_CHAT)!!.name)
    }

    @Test
    fun `a folder renamed during a push is pushed again`() = runBlocking {
        folders.upsert(
            FolderEntity(
                id = "trips",
                chatId = TEST_CHAT,
                parentId = null,
                name = "Trips",
                createdAt = 1_000,
                modifiedAt = 1_000,
                changedAt = 1_000
            )
        )
        folders.markPendingPublish()

        telegram.onFetch = {
            telegram.onFetch = {}
            folders.rename("trips", "Holidays", 9_000)
        }

        drainer().drain(isStopped = { false })

        assertEquals(0, folders.pendingPublishCount())
        assertEquals(
            listOf("Holidays"),
            telegram.uploadedFolderState().folders.map { it.name }
        )
    }

    @Test
    fun `a sync while moving many files publishes each file once`() = runBlocking {
        telegram.documents = (1..5L).map { document(it * 10, harness.caption(manifest("f$it", "p$it.jpg"))) }
        harness.newSync().fullResync()

        folders.upsert(
            FolderEntity(
                id = "new",
                chatId = TEST_CHAT,
                parentId = null,
                name = "New",
                createdAt = 1_000,
                modifiedAt = 1_000,
                changedAt = 1_000
            )
        )

        val ids = (1..5).map { "f$it" }
        files.move(ids, "new", 5_000)
        files.markPendingPublish(ids)

        val edits = mutableListOf<Long>()
        telegram.onEditCaption = { messageId ->
            edits += messageId
            if (edits.size == 1) {
                telegram.documents = telegram.documents.map { it.copy(remoteFileId = it.remoteFileId + "-next") }
                harness.newSync().fullResync()
            }
        }
        val totals = mutableListOf<Int>()

        drainer().drain(isStopped = { false }, onProgress = { _, total -> totals += total })

        assertEquals(listOf(50L, 40L, 30L, 20L, 10L), edits)
        assertEquals(setOf(5), totals.toSet())
        assertEquals(0, files.pendingPublishCount())
        ids.forEach { id ->
            val caption = telegram.editedCaptions.getValue(files.byId(id)!!.messageId!!)

            assertEquals("new", harness.codec.decode(caption, TEST_CHAT)!!.folderId)
        }
    }

    @Test
    fun `a folder renamed while its files publish is published again`() = runBlocking {
        folders.upsert(
            FolderEntity(
                id = "trips",
                chatId = TEST_CHAT,
                parentId = null,
                name = "Trips",
                createdAt = 1_000,
                modifiedAt = 1_000,
                changedAt = 1_000
            )
        )

        telegram.documents = listOf(
            document(20, harness.caption(manifest("f1", "a.jpg", folderPath = "Trips", folderId = "trips")))
        )
        harness.newSync().fullResync()
        files.markPendingPublish(listOf("f1"))

        telegram.onEditCaption = {
            telegram.onEditCaption = {}
            folders.rename("trips", "Holidays", 9_000)
            files.markPendingPublishInFolders(listOf("trips"))
        }

        drainer().drain(isStopped = { false })

        assertEquals(0, files.pendingPublishCount())
        assertEquals("Holidays", harness.codec.decode(telegram.editedCaptions.getValue(20L), TEST_CHAT)!!.folderPath)
    }

    private fun drainer() = PublishOutboxDrainer(
        fileDao = files,
        folderDao = folders,
        pendingDeleteDao = database.pendingDeleteDao(),
        telegramClient = telegram,
        manifestPublisher = FileManifestPublisher(
            telegramClient = telegram,
            manifestCodec = harness.codec,
            folderPathResolver = harness.folderPaths,
            filePartDao = database.filePartDao(),
            captionOverrideDao = database.captionOverrideDao()
        ),
        folderStateSynchronizer = harness.folderState,
        tombstoneDao = database.folderTombstoneDao(),
        database = database
    )
}
