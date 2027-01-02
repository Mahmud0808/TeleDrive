package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.domain.model.BackupSessionStatus
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.BackupTrigger
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class UploadedCopyScanTest : BackupScanFixture() {

    @Test
    fun `a failed upload that reached the channel keeps its local copy`() = runBlocking {
        val path = File(media, "photo.jpg").apply { writeText("pixels") }
        val id = landedUpload(path, channelHash = Hashing.sha256(path))

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        val stored = database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!
        assertEquals(id, stored.id)
        assertEquals(BackupState.BACKED_UP, stored.backupState)
        assertFalse(isQueued(id))
    }

    @Test
    fun `a file edited after its upload reached the channel is backed up again`() = runBlocking {
        val path = File(media, "photo.jpg").apply { writeText("pixels") }
        val id = landedUpload(path, channelHash = "older")

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        val queued = database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!
        assertNotEquals(id, queued.id)
        assertTrue(isQueued(queued.id))
    }

    @Test
    fun `a split file with missing parts is queued again under the same entry`() = runBlocking {
        val path = File(media, "movie.mkv").apply { writeText("frames") }
        val id = splitUpload(path, sentParts = 1)

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        assertEquals(id, database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!.id)
        assertTrue(isQueued(id))
    }

    @Test
    fun `a split file with every part sent is not uploaded again`() = runBlocking {
        val path = File(media, "movie.mkv").apply { writeText("frames") }
        val id = splitUpload(path, sentParts = PARTS)

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        assertEquals(id, database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!.id)
        assertFalse(isQueued(id))
    }

    private suspend fun isQueued(fileId: String): Boolean =
        fileId in database.transferDao().unfinishedFileIds(listOf(fileId))

    private suspend fun landedUpload(source: File, channelHash: String?): String {
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val id = localOnly(source)
        markSent(id, BackupState.UPLOADING)

        val sent = manifest(id, source.name, size = source.length()).copy(contentHash = channelHash)
        harness.telegram.documents = listOf(document(MESSAGE, harness.caption(sent)))

        return id
    }

    private suspend fun splitUpload(source: File, sentParts: Int): String {
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val id = localOnly(source)
        markSent(id, BackupState.BACKED_UP)
        database.fileDao().setPartCount(id, PARTS)

        repeat(sentParts) { index ->
            database.filePartDao().upsert(
                FilePartEntity(
                    fileId = id,
                    partIndex = index,
                    chatId = TEST_CHAT,
                    messageId = MESSAGE + index,
                    remoteFileId = "r$index",
                    remoteUniqueId = "u$index",
                    plainOffset = index.toLong(),
                    plainSize = 1,
                    storedSize = 1,
                    uploadedAt = 1
                )
            )
        }

        return id
    }

    private suspend fun markSent(fileId: String, state: BackupState) {
        database.backupDao().activeSessions().forEach {
            database.backupDao().setSessionStatus(it.id, BackupSessionStatus.COMPLETED, 1)
        }

        database.fileDao().setRemoteMapping(
            id = fileId,
            chatId = TEST_CHAT,
            messageId = MESSAGE,
            remoteFileId = "r10",
            remoteUniqueId = "u10",
            state = state,
            encrypted = false,
            iconFileId = null
        )
    }

    private companion object {
        const val MESSAGE = 10L
        const val PARTS = 2
    }
}
