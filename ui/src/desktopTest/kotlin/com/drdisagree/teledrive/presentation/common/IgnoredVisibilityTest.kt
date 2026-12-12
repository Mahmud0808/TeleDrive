package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.IgnoredFile
import java.nio.file.Files
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IgnoredVisibilityTest {
    @Test
    fun `only missing ignored local-only entries in readable folders are hidden`() {
        val directory = Files.createTempDirectory("ignored-visibility").toFile()
        try {
            val photo = directory.resolve("photo.jpg")
            photo.writeText("photo")
            val item = file(photo.absolutePath)
            val ignored = listOf(IgnoredFile("i", null, photo.absolutePath, photo.name, 5, null, 0))
            assertFalse(item.hideMissingIgnored(ignored))
            assertTrue(item.isIgnoredBy(ignored))
            photo.delete()
            assertTrue(item.hideMissingIgnored(ignored))
            assertFalse(item.hideMissingIgnored(emptyList()))
            assertFalse(item.copy(chatId = 1, messageId = 2).hideMissingIgnored(ignored))
            assertFalse(item.copy(localPath = null).hideMissingIgnored(ignored))
            directory.delete()
            assertFalse(item.hideMissingIgnored(ignored))
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun file(path: String) = DriveFile(
        id = "1", folderId = null, name = "photo.jpg", sizeBytes = 5,
        mimeType = "image/jpeg", category = FileCategory.IMAGE, localPath = path,
        contentHash = null, chatId = null, messageId = null, remoteFileId = null,
        remoteUniqueId = null, backupState = BackupState.NONE, isHidden = false,
        isArchived = false, isFavorite = false, isEncrypted = false, width = null,
        height = null, durationMs = null, trashedAt = null, createdAt = 0,
        modifiedAt = 0, addedAt = 0
    )
}
