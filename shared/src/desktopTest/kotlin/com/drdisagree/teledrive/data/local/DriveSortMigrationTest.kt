package com.drdisagree.teledrive.data.local

import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class DriveSortMigrationTest {

    @Test
    fun `a drive keeps its settings and starts without its own sort`() = runBlocking {
        val file = File.createTempFile("teledrive-v32", ".db")
        file.delete()

        createLegacyDatabase(
            file,
            version = 32,
            """INSERT INTO storage_channels (chatId, title, backupFolders, pausedBackupFolders,
                   replacingBackupFolders, backupPaused, ownKey, sharedKey, encryptUploads, photoPath,
                   defaultsSeeded, remoteFileCount, addedAt, lastOpenedAt)
                   VALUES ($DRIVE, 'TeleDrive', '/DCIM', '/DCIM/Trips', '/DCIM/Camera', 1, 1, 0, 1,
                   '/photo.jpg', 1, 3, 1, 2)"""
        )

        val database = openMigrated(file)

        try {
            assertEquals(
                StorageChannelEntity(
                    chatId = DRIVE,
                    title = "TeleDrive",
                    backupFolders = "/DCIM",
                    pausedBackupFolders = "/DCIM/Trips",
                    replacingBackupFolders = "/DCIM/Camera",
                    backupPaused = true,
                    ownKey = true,
                    encryptUploads = true,
                    photoPath = "/photo.jpg",
                    defaultsSeeded = true,
                    remoteFileCount = 3,
                    fileSortField = null,
                    fileSortDirection = null,
                    folderSortField = null,
                    folderSortDirection = null,
                    addedAt = 1,
                    lastOpenedAt = 2
                ),
                database.storageChannelDao().byId(DRIVE)
            )
        } finally {
            database.close()
            file.delete()
        }
    }

    private companion object {
        const val DRIVE = 7L
    }
}
