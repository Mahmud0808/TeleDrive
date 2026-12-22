package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.transfer.FileParts
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderEntry
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderState
import com.drdisagree.teledrive.domain.repository.SyncStats
import java.util.Base64
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class RepeatSyncTest {

    private val harness = SyncHarness()
    private val telegram = harness.telegram

    @After
    fun tearDown() = harness.close()

    @Test
    fun `syncing an unchanged channel again rewrites nothing`() = runBlocking {
        telegram.publishFolderState(
            RemoteFolderState(
                folders = listOf(
                    RemoteFolderEntry(id = "trips", name = "Trips", createdAt = 1, modifiedAt = 1)
                )
            )
        )
        val split = manifest("f3", "big.mkv", size = 9_000_000_000)
        telegram.documents = listOf(
            document(20, harness.caption(manifest("f1", "a.jpg"))),
            document(21, harness.caption(manifest("f2", "b.jpg", folderPath = "Trips", folderId = "trips"))),
            document(22, harness.caption(FileParts.asFirstPart(split, 2))),
            document(
                23,
                harness.caption(
                    split.copy(
                        version = RemoteFileManifest.PART_VERSION,
                        partCount = 2,
                        partIndex = 1,
                        partOffset = FileParts.offsetOf(1),
                        partSize = FileParts.sizeOf(1, split.sizeBytes)
                    )
                )
            ),
            document(24, "")
        ).withIdVersion(ANDROID_ID_VERSION)

        stats(harness.newSync().fullResync())

        telegram.documents = telegram.documents.map {
            it.copy(remoteFileId = persistentId("${it.messageId}-next-session", ANDROID_ID_VERSION))
        }
        val second = stats(harness.newSync().fullResync())

        assertEquals(0, second.inserted)
        assertEquals(0, second.updated)
        harness.database.fileDao().byIds(listOf("f1", "f2")).forEach { entity ->
            assertEquals(persistentId("${entity.messageId}-next-session", ANDROID_ID_VERSION), entity.remoteFileId)
        }
    }

    @Test
    fun `ids another client wrote are replaced by this client's own`() = runBlocking {
        telegram.documents = listOf(
            document(30, harness.caption(manifest("g1", "a.mp4"))),
            document(31, harness.caption(manifest("g2", "b.jpg")))
        ).withIdVersion(DESKTOP_ID_VERSION)
        stats(harness.newSync().fullResync())

        telegram.documents = telegram.documents.withIdVersion(ANDROID_ID_VERSION)
        val second = stats(harness.newSync().fullResync())

        assertEquals(0, second.updated)

        val stored = harness.database.fileDao().byIds(listOf("g1", "g2"))
        assertEquals(2, stored.size)
        stored.forEach { entity ->
            val expected = telegram.documents.first { it.messageId == entity.messageId }.remoteFileId
            assertNotNull(entity.remoteFileId)
            assertEquals(expected, entity.remoteFileId)
        }
    }

    private fun List<RemoteDocument>.withIdVersion(version: Int) = map {
        it.copy(remoteFileId = persistentId("${it.messageId}", version))
    }

    private fun persistentId(seed: String, version: Int): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(seed.encodeToByteArray() + version.toByte())

    private fun stats(result: AppResult<SyncStats>): SyncStats =
        (result as AppResult.Success).value

    private companion object {
        const val ANDROID_ID_VERSION = 4
        const val DESKTOP_ID_VERSION = 5
    }
}
