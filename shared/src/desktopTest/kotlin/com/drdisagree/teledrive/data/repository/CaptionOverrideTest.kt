package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.publish.PublishOutboxDrainer
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.transfer.FileParts
import com.drdisagree.teledrive.data.local.dao.CaptionOverrideDao
import com.drdisagree.teledrive.data.local.NameSortKey
import com.drdisagree.teledrive.data.local.entity.CaptionOverrideEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.data.remote.telegram.FolderStateCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteCaptionOverride
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderEntry
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderState
import java.security.SecureRandom
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptionOverrideTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val files = database.fileDao()
    private val overrides = database.captionOverrideDao()
    private val telegram = harness.telegram

    @After
    fun tearDown() = harness.close()

    @Test
    fun `a rename Telegram refuses is kept and survives a resync`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        refuseEdits()
        rename("f1", "b.webp")

        assertTrue(drainer().drain(isStopped = { false }))

        val saved = telegram.uploadedFolderState().captionOverrides.single()
        assertEquals(20L, saved.messageId)
        assertEquals("b.webp", decode(saved.caption).name)
        assertEquals(0, overrides.pendingCount(TEST_CHAT))
        assertFalse(files.byId("f1")!!.pendingPublish)

        harness.newSync().fullResync()

        val row = files.byId("f1")!!
        assertEquals("b.webp", row.name)
        assertFalse(row.pendingPublish)
        assertTrue(telegram.editedCaptions.isEmpty())
    }

    @Test
    fun `later changes update the saved copy without asking Telegram again`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        refuseEdits()
        rename("f1", "b.webp")
        drainer().drain(isStopped = { false })

        val first = overrides.byMessage(TEST_CHAT, 20)!!
        var edits = 0
        telegram.onEditCaption = { edits++ }

        rename("f1", "c.webp")
        assertTrue(drainer().drain(isStopped = { false }))

        assertEquals(0, edits)
        val second = overrides.byMessage(TEST_CHAT, 20)!!
        assertTrue(second.clock > first.clock)
        assertFalse(second.pendingPublish)
        assertEquals("c.webp", decode(telegram.uploadedFolderState().captionOverrides.single().caption).name)
    }

    @Test
    fun `a refused edit on a deleted message saves nothing`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        val uploadsBefore = telegram.uploads.size
        telegram.documents = emptyList()
        refuseEdits()
        rename("f1", "b.webp")

        drainer().drain(isStopped = { false })

        assertNull(overrides.byMessage(TEST_CHAT, 20))
        assertEquals(uploadsBefore, telegram.uploads.size)
    }

    @Test
    fun `other edit failures save nothing`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        rename("f1", "b.webp")
        val failures = listOf(
            TelegramException(400, "MESSAGE_NOT_MODIFIED"),
            TelegramException(400, "MESSAGE_TOO_LONG"),
            TelegramException(400, "Message not found"),
            TelegramException(403, "CHAT_WRITE_FORBIDDEN"),
            TelegramException(500, "Internal Server Error"),
            TelegramException(429, "Too Many Requests: retry after 3", retryAfterSeconds = 3)
        )

        for (failure in failures) {
            telegram.onEditCaption = { throw failure }
            val result = publisher().publish(files.byId("f1")!!)

            assertTrue(failure.message, result is AppResult.Failure)
            assertNull(failure.message, overrides.byMessage(TEST_CHAT, 20))
        }

        val rateLimited = (publisher().publish(files.byId("f1")!!) as AppResult.Failure).error
        assertEquals(AppError.RateLimited(3), rateLimited)
    }

    @Test
    fun `a fresh install reads the saved name folder and flags`() = runBlocking {
        val saved = manifest("f1", "b.webp", folderPath = "Trips", folderId = "trips").copy(favorite = true)
        telegram.documents = listOf(document(20, harness.caption(manifest("f1", "a.webp"))))
        telegram.publishFolderState(
            RemoteFolderState(
                folders = listOf(RemoteFolderEntry(id = "trips", name = "Trips", createdAt = 1, modifiedAt = 1)),
                captionOverrides = listOf(RemoteCaptionOverride(20, harness.caption(saved), 5_000))
            )
        )

        harness.newSync().fullResync()

        val row = files.byId("f1")!!
        assertEquals("b.webp", row.name)
        assertEquals("trips", row.folderId)
        assertTrue(row.isFavorite)
        assertFalse(row.pendingPublish)
        assertTrue(telegram.editedCaptions.isEmpty())
    }

    @Test
    fun `a saved change from another device is applied live`() = runBlocking {
        val sync = harness.newSync()
        telegram.documents = listOf(document(20, harness.caption(manifest("f1", "a.webp"))))
        sync.fullResync()

        telegram.publishFolderState(
            RemoteFolderState(
                captionOverrides = listOf(
                    RemoteCaptionOverride(20, harness.caption(manifest("f1", "b.webp", modifiedAt = 3_000)), 5_000)
                )
            ),
            messageId = 50
        )

        sync.applyRemoteChanges(TEST_CHAT, setOf(50), emptySet())

        val row = files.byId("f1")!!
        assertEquals("b.webp", row.name)
        assertFalse(row.pendingPublish)
        assertEquals(0, harness.scheduler.kicks)
        assertTrue(telegram.uploads.isEmpty())
        assertTrue(telegram.editedCaptions.isEmpty())
    }

    @Test
    fun `a local change still waiting merges with a saved change from another device`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        files.setFavorite(listOf("f1"), true)
        files.markPendingPublish(listOf("f1"))
        telegram.publishFolderState(
            RemoteFolderState(
                captionOverrides = listOf(
                    RemoteCaptionOverride(20, harness.caption(manifest("f1", "b.webp", modifiedAt = 3_000)), 5_000)
                )
            )
        )

        harness.newSync().fullResync()

        val row = files.byId("f1")!!
        assertEquals("b.webp", row.name)
        assertTrue(row.isFavorite)
        assertTrue(row.pendingPublish)
    }

    @Test
    fun `the newest saved change wins between devices`() = runBlocking {
        put(listOf(CaptionOverrideEntity(TEST_CHAT, 20, "old", 10)))
        telegram.publishFolderState(
            RemoteFolderState(captionOverrides = listOf(RemoteCaptionOverride(20, "remote", 20)))
        )

        val pulled = harness.folderState.pull()

        assertEquals(setOf(20L), pulled.changedOverrides)
        assertEquals("remote", overrides.byMessage(TEST_CHAT, 20)!!.caption)

        put(listOf(CaptionOverrideEntity(TEST_CHAT, 20, "mine", 30, pendingPublish = true)))
        assertTrue(harness.folderState.pull().changedOverrides.isEmpty())
        assertTrue(overrides.byMessage(TEST_CHAT, 20)!!.pendingPublish)

        harness.folderState.push()

        assertEquals("mine", telegram.uploadedFolderState().captionOverrides.single().caption)
        assertFalse(overrides.byMessage(TEST_CHAT, 20)!!.pendingPublish)
    }

    @Test
    fun `equal clocks settle on the same caption everywhere`() {
        val a = RemoteCaptionOverride(20, "a", 10)
        val b = RemoteCaptionOverride(20, "b", 10)

        assertEquals(listOf(b), CaptionOverrideMerge.merge(listOf(a), listOf(b)))
        assertEquals(listOf(b), CaptionOverrideMerge.merge(listOf(b), listOf(a)))
    }

    @Test
    fun `pulling applies saved changes while folder edits wait to be pushed`() = runBlocking {
        database.folderDao().upsert(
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
        database.folderDao().markPendingPublish()
        telegram.publishFolderState(
            RemoteFolderState(captionOverrides = listOf(RemoteCaptionOverride(20, "remote", 20)))
        )

        val pulled = harness.folderState.pull()

        assertEquals(0, pulled.folderChanges)
        assertEquals(setOf(20L), pulled.changedOverrides)
        assertEquals("remote", overrides.byMessage(TEST_CHAT, 20)!!.caption)
        assertEquals(1, database.folderDao().pendingPublishCount())
    }

    @Test
    fun `a full scan forgets saved changes of deleted messages only`() = runBlocking {
        telegram.documents = listOf(
            document(20, harness.caption(manifest("f2", "b.webp"))),
            document(10, harness.caption(manifest("f1", "a.webp")))
        )
        val future = System.currentTimeMillis() + 60_000
        put(
            listOf(
                CaptionOverrideEntity(TEST_CHAT, 15, "deleted", 10),
                CaptionOverrideEntity(TEST_CHAT, 12, "waiting", 10, pendingPublish = true),
                CaptionOverrideEntity(TEST_CHAT, 14, "written during scan", future),
                CaptionOverrideEntity(TEST_CHAT, 30, "newer than the scan", 10)
            )
        )

        harness.newSync().fullResync()

        val gone = overrides.byMessage(TEST_CHAT, 15)!!
        assertEquals("", gone.caption)
        assertTrue(gone.pendingPublish)
        assertTrue(gone.clock > 10)
        assertEquals("waiting", overrides.byMessage(TEST_CHAT, 12)!!.caption)
        assertEquals("written during scan", overrides.byMessage(TEST_CHAT, 14)!!.caption)
        assertEquals("newer than the scan", overrides.byMessage(TEST_CHAT, 30)!!.caption)
        assertTrue(harness.scheduler.kicks > 0)

        harness.folderState.push()

        val pushed = telegram.uploadedFolderState().captionOverrides.associateBy { it.messageId }
        assertEquals("", pushed.getValue(15).caption)
        assertEquals("a.webp", files.byId("f1")!!.name)
    }

    @Test
    fun `an incremental scan forgets nothing`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        put(listOf(CaptionOverrideEntity(TEST_CHAT, 15, "kept", 10)))

        harness.newSync().incrementalSync()

        assertEquals("kept", overrides.byMessage(TEST_CHAT, 15)!!.caption)
    }

    @Test
    fun `a removal from another device stops the saved name from applying`() = runBlocking {
        put(listOf(CaptionOverrideEntity(TEST_CHAT, 20, harness.caption(manifest("f1", "b.webp")), 10)))
        telegram.documents = listOf(document(20, harness.caption(manifest("f1", "a.webp"))))
        telegram.publishFolderState(
            RemoteFolderState(captionOverrides = listOf(RemoteCaptionOverride(20, "", 20)))
        )

        harness.newSync().fullResync()

        assertEquals("", overrides.byMessage(TEST_CHAT, 20)!!.caption)
        assertEquals("a.webp", files.byId("f1")!!.name)
    }

    @Test
    fun `old removals are dropped after the retention period`() = runBlocking {
        val now = System.currentTimeMillis()
        val old = now - 200L * 24 * 60 * 60 * 1000
        val recent = now - 24L * 60 * 60 * 1000
        put(
            listOf(
                CaptionOverrideEntity(TEST_CHAT, 15, "", old),
                CaptionOverrideEntity(TEST_CHAT, 16, "", recent),
                CaptionOverrideEntity(TEST_CHAT, 17, "kept", old)
            )
        )
        telegram.publishFolderState(
            RemoteFolderState(captionOverrides = listOf(RemoteCaptionOverride(18, "", old)))
        )

        harness.folderState.push()

        assertEquals(
            listOf(16L, 17L),
            telegram.uploadedFolderState().captionOverrides.map { it.messageId }
        )
        assertNull(overrides.byMessage(TEST_CHAT, 15))
        assertNull(overrides.byMessage(TEST_CHAT, 18))
        assertEquals("", overrides.byMessage(TEST_CHAT, 16)!!.caption)
        assertEquals("kept", overrides.byMessage(TEST_CHAT, 17)!!.caption)
    }

    @Test
    fun `folder documents without saved changes keep their old shape`() {
        val plain = FolderStateCodec.encode(RemoteFolderState())
        assertFalse(plain.contains("\"co\""))

        val decoded = FolderStateCodec.decode("""{"v":1,"co":[{"m":20,"c":"x","t":5}],"zz":1}""")
        assertEquals(listOf(RemoteCaptionOverride(20, "x", 5)), decoded.captionOverrides)
        assertEquals(setOf("zz"), decoded.extra.keys)
        assertTrue(FolderStateCodec.decode("""{"v":1}""").captionOverrides.isEmpty())
    }

    @Test
    fun `an encrypted drive keeps its refused rename encrypted`() = runBlocking {
        val store = mutableMapOf<String, ByteArray>()
        val harness = SyncHarness(
            object : WrappedKeyRepository {
                override fun getOrCreate(name: String, sizeBytes: Int) =
                    store.getOrPut(name) { ByteArray(sizeBytes).also(SecureRandom()::nextBytes) }

                override fun wasRecreated(name: String) = false
                override fun get(name: String) = store[name]
                override fun exists(name: String) = name in store

                override fun store(name: String, key: ByteArray) {
                    store[name] = key
                }
            }
        )

        harness.use { encryptedRenameSurvives(it) }
    }

    private suspend fun encryptedRenameSurvives(harness: SyncHarness) {
        val files = harness.database.fileDao()
        val telegram = harness.telegram

        harness.driveKeys.markOwnKey(TEST_CHAT)
        harness.driveKeys.createOwnKey(TEST_CHAT)

        val encrypted = manifest("f1", "a.webp").copy(encrypted = true)
        telegram.documents = listOf(document(20, harness.codec.encode(encrypted, encrypt = true, chatId = TEST_CHAT)))
        harness.newSync().fullResync()
        assertTrue(files.byId("f1")!!.isEncrypted)

        telegram.onEditCaption = { throw TelegramException(400, "MESSAGE_ID_INVALID") }
        files.rename("f1", "b.webp", NameSortKey.of("b.webp"), System.currentTimeMillis())
        files.markPendingPublish(listOf("f1"))

        drainer(harness).drain(isStopped = { false })

        val saved = harness.database.captionOverrideDao().byMessage(TEST_CHAT, 20)!!.caption
        assertFalse(saved.contains("b.webp"))
        assertEquals("b.webp", harness.codec.decode(saved, TEST_CHAT)!!.name)

        harness.newSync().fullResync()
        assertEquals("b.webp", files.byId("f1")!!.name)
    }

    @Test
    fun `a split file keeps its refused rename on the first part`() = runBlocking {
        val whole = manifest(SPLIT_ID, "movie.webp", SPLIT_SIZE)
        telegram.documents = listOf(
            document(12, harness.caption(partOf(whole, 2)), FileParts.PART_SIZE),
            document(11, harness.caption(partOf(whole, 1)), FileParts.PART_SIZE),
            document(10, harness.caption(FileParts.asFirstPart(whole, 3)), FileParts.PART_SIZE)
        )
        harness.newSync().fullResync()

        refuseEdits()
        rename(SPLIT_ID, "renamed.webp")

        drainer().drain(isStopped = { false })

        val saved = decode(overrides.byMessage(TEST_CHAT, 10)!!.caption)
        assertEquals("renamed.webp", saved.name)
        assertEquals(3, saved.partCount)

        harness.newSync().fullResync()
        assertEquals("renamed.webp", files.byId(SPLIT_ID)!!.name)
        assertEquals(listOf(0, 1, 2), database.filePartDao().partsOf(SPLIT_ID).map { it.partIndex })
    }

    @Test
    fun `a stale snapshot never overwrites a newer saved change`() = runBlocking {
        put(listOf(CaptionOverrideEntity(TEST_CHAT, 20, "newer", 30)))

        assertEquals(-1L, overrides.insertIfAbsent(CaptionOverrideEntity(TEST_CHAT, 20, "remote", 20)))
        assertEquals(0, overrides.replaceIfUnchanged(TEST_CHAT, 20, "remote", 40, false, 10, "old"))
        assertEquals("newer", overrides.byMessage(TEST_CHAT, 20)!!.caption)
    }

    @Test
    fun `a saved change written by a pull mid save is not overwritten by an older clock`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        refuseEdits()
        rename("f1", "b.webp")
        drainer().drain(isStopped = { false })

        val far = System.currentTimeMillis() + 3_600_000
        var raced = false
        val racing = object : CaptionOverrideDao by overrides {
            override suspend fun replaceIfUnchanged(
                chatId: Long,
                messageId: Long,
                caption: String,
                clock: Long,
                pending: Boolean,
                expectedClock: Long,
                expectedCaption: String
            ): Int {
                if (!raced) {
                    raced = true
                    overrides.replaceIfUnchanged(
                        chatId, messageId, "remote", far, false, expectedClock, expectedCaption
                    )
                }

                return overrides.replaceIfUnchanged(
                    chatId, messageId, caption, clock, pending, expectedClock, expectedCaption
                )
            }
        }

        rename("f1", "c.webp")

        FileManifestPublisher(telegram, harness.codec, harness.folderPaths, database.filePartDao(), racing)
            .publish(files.byId("f1")!!)

        val saved = overrides.byMessage(TEST_CHAT, 20)!!
        assertTrue(raced)
        assertEquals("c.webp", decode(saved.caption).name)
        assertTrue(saved.clock > far)
        assertTrue(saved.pendingPublish)
    }

    @Test
    fun `a scan uses saved changes that arrive while it runs`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        telegram.onFetch = {
            telegram.onFetch = {}
            put(
                listOf(
                    CaptionOverrideEntity(
                        chatId = TEST_CHAT,
                        messageId = 20,
                        caption = harness.caption(manifest("f1", "b.webp", modifiedAt = 3_000)),
                        clock = 5_000
                    )
                )
            )
        }

        harness.newSync().fullResync()

        assertEquals("b.webp", files.byId("f1")!!.name)
    }

    @Test
    fun `a rename saved during a push stays queued for the next push`() = runBlocking {
        syncOne(manifest("f1", "a.webp"))
        refuseEdits()
        rename("f1", "b.webp")
        drainer().drain(isStopped = { false })

        telegram.onUpload = {
            telegram.onUpload = {}
            rename("f1", "c.webp")
            publisher().publish(files.byId("f1")!!)
        }

        harness.folderState.push()

        assertEquals("b.webp", decode(telegram.uploadedFolderState().captionOverrides.single().caption).name)
        assertEquals("c.webp", decode(overrides.byMessage(TEST_CHAT, 20)!!.caption).name)
        assertTrue(harness.folderState.hasPendingOverrides())

        harness.folderState.push()

        assertEquals("c.webp", decode(telegram.uploadedFolderState().captionOverrides.single().caption).name)
        assertFalse(harness.folderState.hasPendingOverrides())
    }

    private suspend fun put(rows: List<CaptionOverrideEntity>) = rows.forEach { row ->
        val current = overrides.byMessage(row.chatId, row.messageId)
        if (current == null) {
            overrides.insertIfAbsent(row)
        } else {
            overrides.replaceIfUnchanged(
                chatId = row.chatId,
                messageId = row.messageId,
                caption = row.caption,
                clock = row.clock,
                pending = row.pendingPublish,
                expectedClock = current.clock,
                expectedCaption = current.caption
            )
        }
    }

    private suspend fun syncOne(manifest: RemoteFileManifest) {
        telegram.documents = listOf(document(20, harness.caption(manifest)))
        harness.newSync().fullResync()
    }

    private suspend fun rename(id: String, name: String) {
        files.rename(id, name, NameSortKey.of(name), System.currentTimeMillis())
        files.markPendingPublish(listOf(id))
    }

    private fun refuseEdits() {
        telegram.onEditCaption = { throw TelegramException(400, "MESSAGE_ID_INVALID") }
    }

    private fun decode(caption: String) = harness.codec.decode(caption, TEST_CHAT)!!

    private fun partOf(manifest: RemoteFileManifest, index: Int) = manifest.copy(
        version = RemoteFileManifest.PART_VERSION,
        partCount = 3,
        partIndex = index,
        partOffset = FileParts.offsetOf(index),
        partSize = FileParts.sizeOf(index, SPLIT_SIZE)
    )

    private fun publisher(on: SyncHarness = harness) = FileManifestPublisher(
        on.telegram, on.codec, on.folderPaths, on.database.filePartDao(), on.database.captionOverrideDao()
    )

    private fun drainer(on: SyncHarness = harness) = PublishOutboxDrainer(
        fileDao = on.database.fileDao(),
        folderDao = on.database.folderDao(),
        pendingDeleteDao = on.database.pendingDeleteDao(),
        telegramClient = on.telegram,
        manifestPublisher = publisher(on),
        folderStateSynchronizer = on.folderState,
        tombstoneDao = on.database.folderTombstoneDao(),
        database = on.database
    )

    private companion object {
        const val SPLIT_ID = "split"
        val SPLIT_SIZE = FileParts.PART_SIZE * 2 + 1_000
    }
}
