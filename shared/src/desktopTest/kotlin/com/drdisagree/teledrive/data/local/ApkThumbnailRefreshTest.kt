package com.drdisagree.teledrive.data.local

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ApkThumbnailRefreshTest {

    @Test
    fun `cached icons of local apks are made again and other thumbnails stay`() = runBlocking {
        val file = File.createTempFile("teledrive-v31", ".db")
        file.delete()

        createLegacyDatabase(
            file,
            version = 31,
            row("local", "app.apk", APK, "'/sdcard/app.apk'"),
            row("untyped", "OTHER.APK", "application/octet-stream", "'/sdcard/OTHER.APK'"),
            row("remote", "gone.apk", APK, "NULL"),
            row("photo", "a.jpg", "image/jpeg", "'/sdcard/a.jpg'"),
            thumbnail("local"),
            thumbnail("untyped"),
            thumbnail("remote"),
            thumbnail("photo")
        )

        val database = openMigrated(file)
        try {
            val thumbnails = database.thumbnailDao()

            assertNull(thumbnails.byFileId("local"))
            assertNull(thumbnails.byFileId("untyped"))
            assertNotNull(thumbnails.byFileId("remote"))
            assertNotNull(thumbnails.byFileId("photo"))
        } finally {
            database.close()
            file.delete()
        }
    }

    private fun row(id: String, name: String, mimeType: String, localPath: String) =
        """INSERT INTO files (id, folderId, name, sizeBytes, mimeType, category, localPath,
               contentHash, chatId, messageId, remoteFileId, remoteUniqueId, backupState,
               isHidden, isArchived, isFavorite, isAvailableOffline, isEncrypted, width, height,
               durationMs, trashedAt, preTrashFolderId, pendingPublish, partCount, iconFileId,
               createdAt, modifiedAt, addedAt, manifestExtra, remoteBase)
               VALUES ('$id', NULL, '$name', 10, '$mimeType', 'OTHER', $localPath, NULL, 7, 40,
               'remote-$id', 'unique-$id', 'BACKED_UP', 0, 0, 0, 0, 0, NULL, NULL, NULL, NULL,
               NULL, 0, 0, NULL, 1, 1, 1, NULL, NULL)"""

    private fun thumbnail(fileId: String) =
        """INSERT INTO thumbnails (fileId, path, encrypted, width, height, sizeBytes,
               generatedAt, lastAccessAt)
               VALUES ('$fileId', '/cache/$fileId.thumb', 0, 512, 512, 10, 1, 1)"""

    private companion object {
        const val APK = "application/vnd.android.package-archive"
    }
}
