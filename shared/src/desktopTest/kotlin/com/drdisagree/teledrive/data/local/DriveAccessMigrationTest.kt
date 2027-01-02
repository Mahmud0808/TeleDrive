package com.drdisagree.teledrive.data.local

import com.drdisagree.teledrive.data.local.dao.DriveAccessRow
import com.drdisagree.teledrive.domain.model.DriveAccess
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class DriveAccessMigrationTest {

    @Test
    fun `a drive from an older version stays owned`() = runBlocking {
        val file = File.createTempFile("teledrive-v33", ".db")
        file.delete()

        createLegacyDatabase(
            file,
            version = 33,
            """INSERT INTO storage_channels (chatId, title, backupFolders, pausedBackupFolders,
                   replacingBackupFolders, backupPaused, ownKey, sharedKey, encryptUploads, photoPath,
                   defaultsSeeded, remoteFileCount, addedAt, lastOpenedAt)
                   VALUES ($DRIVE, 'TeleDrive', '', '', '', 0, 0, 1, 1, NULL, 1, 3, 1, 2)"""
        )

        val database = openMigrated(file)

        try {
            val channels = database.storageChannelDao()
            assertEquals(DriveAccess.OWNER, channels.byId(DRIVE)?.access)
            assertEquals(emptyList<DriveAccessRow>(), channels.guestDrives())

            channels.setAccess(DRIVE, DriveAccess.VIEW)
            assertEquals(listOf(DriveAccessRow(DRIVE, DriveAccess.VIEW)), channels.guestDrives())
        } finally {
            database.close()
            file.delete()
        }
    }

    private companion object {
        const val DRIVE = 7L
    }
}
