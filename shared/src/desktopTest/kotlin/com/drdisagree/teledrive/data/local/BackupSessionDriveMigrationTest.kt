package com.drdisagree.teledrive.data.local

import com.drdisagree.teledrive.domain.model.BackupSessionStatus
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupSessionDriveMigrationTest {

    @Test
    fun `an unfinished session is split into one per drive`() = runBlocking {
        val file = File.createTempFile("teledrive-v30", ".db")
        file.delete()

        createLegacyDatabase(
            file,
            version = 30,
            session("mixed", "PAUSED"),
            session("empty", "RUNNING"),
            session("done", "COMPLETED"),
            transfer("a", chatId = PHOTOS, state = "COMPLETED", sessionId = "mixed"),
            transfer("b", chatId = PHOTOS, state = "PAUSED", sessionId = "mixed"),
            transfer("c", chatId = WORK, state = "PAUSED", sessionId = "mixed"),
            transfer("d", chatId = WORK, state = "CANCELLED", sessionId = "mixed"),
            transfer("e", chatId = WORK, state = "COMPLETED", sessionId = "done")
        )

        val database = openMigrated(file)

        try {
            val sessions = database.backupDao().activeSessions().associateBy { it.chatId }
            assertEquals(setOf<Long?>(PHOTOS, WORK), sessions.keys)

            val first = sessions.getValue(PHOTOS)
            assertEquals(BackupSessionStatus.PAUSED, first.status)
            assertEquals(2, first.totalFiles)
            assertEquals(1, first.completedFiles)
            assertEquals(2 * SIZE, first.totalBytes)
            assertEquals(SIZE, first.transferredBytes)
            assertEquals(1, sessions.getValue(WORK).totalFiles)

            val transfers = database.transferDao()
            assertEquals(setOf("a", "b"), transfers.bySession(first.id).map { it.id }.toSet())
            assertEquals(listOf("e"), transfers.bySession("done").map { it.id })

            val done = database.backupDao().sessionById("done")!!
            assertEquals(BackupSessionStatus.COMPLETED, done.status)
            assertNull(done.chatId)
        } finally {
            database.close()
            file.delete()
        }
    }

    private fun session(id: String, status: String) =
        """INSERT INTO backup_sessions (id, `trigger`, status, totalFiles, completedFiles, failedFiles,
               skippedFiles, totalBytes, transferredBytes, startedAt, completedAt)
               VALUES ('$id', 'MANUAL', '$status', 4, 1, 0, 0, 40, 10, 1, NULL)"""

    private fun transfer(id: String, chatId: Long, state: String, sessionId: String) =
        """INSERT INTO transfers (id, type, fileId, displayName, localPath, chatId, messageId,
               remoteFileId, telegramFileId, sizeBytes, transferredBytes, state, priority,
               errorMessage, backupSessionId, speedBytesPerSecond, stage, createdAt, updatedAt,
               completedAt)
               VALUES ('$id', 'BACKUP', '$id', '$id', NULL, $chatId, NULL, NULL, NULL, $SIZE, 0,
               '$state', 0, NULL, '$sessionId', 0, NULL, 1, 1, NULL)"""

    private companion object {
        const val PHOTOS = 7L
        const val WORK = 8L
        const val SIZE = 10L
    }
}
