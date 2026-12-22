package com.drdisagree.teledrive.data.local

import com.drdisagree.teledrive.domain.model.FileCategory
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class UnknownMimeRepairTest {

    @Test
    fun `files typed before their extension was known become playable media`() = runBlocking {
        val database = File.createTempFile("teledrive-v18", ".db").let { file ->
            file.delete()
            createLegacyDatabase(
                file,
                version = 18,
                row("show", "Episode 1.TS", "application/octet-stream", "OTHER"),
                row("clip", "holiday.avi", "application/x-troff-msvideo", "OTHER"),
                row("song", "track.wma", "application/octet-stream", "OTHER"),
                row("blob", "data.bin", "application/octet-stream", "OTHER"),
                row("photo", "a.jpg", "image/jpeg", "IMAGE")
            )
            openMigrated(file)
        }

        try {
            val files = database.fileDao()

            assertEquals("video/mp2t", files.byId("show")!!.mimeType)
            assertEquals(FileCategory.VIDEO, files.byId("show")!!.category)
            assertEquals("video/x-msvideo", files.byId("clip")!!.mimeType)
            assertEquals(FileCategory.VIDEO, files.byId("clip")!!.category)
            assertEquals("audio/x-ms-wma", files.byId("song")!!.mimeType)
            assertEquals(FileCategory.AUDIO, files.byId("song")!!.category)
            assertEquals("application/octet-stream", files.byId("blob")!!.mimeType)
            assertEquals(FileCategory.OTHER, files.byId("blob")!!.category)
            assertEquals("image/jpeg", files.byId("photo")!!.mimeType)
            assertEquals(FileCategory.IMAGE, files.byId("photo")!!.category)
        } finally {
            database.close()
        }
    }

    private fun row(id: String, name: String, mimeType: String, category: String) =
        """INSERT INTO files (id, folderId, name, sizeBytes, mimeType, category, localPath,
               contentHash, chatId, messageId, remoteFileId, remoteUniqueId, backupState,
               isHidden, isArchived, isFavorite, isAvailableOffline, isEncrypted, width, height,
               durationMs, trashedAt, preTrashFolderId, pendingPublish, partCount, iconFileId,
               createdAt, modifiedAt, addedAt, manifestExtra, remoteBase)
               VALUES ('$id', NULL, '$name', 10, '$mimeType', '$category', NULL, NULL, 7, 40,
               'remote-$id', 'unique-$id', 'BACKED_UP', 0, 0, 0, 0, 0, NULL, NULL, NULL, NULL,
               NULL, 0, 0, NULL, 1, 1, 1, NULL, NULL)"""
}
