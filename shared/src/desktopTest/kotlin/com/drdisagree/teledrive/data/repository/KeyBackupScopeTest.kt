package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.KeyBackupCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyBackupScopeTest {

    private val harness = KeyBackupHarness()
    private val telegram = harness.telegram
    private val repository = harness.repository
    private val driveKeys = harness.driveKeys

    @After
    fun cleanUp() = harness.close()

    private suspend fun backUpOldDrive() {
        assertEquals(
            AppResult.Success(Unit),
            repository.createBackup(OLD, OLD_PASSPHRASE.toCharArray(), OLD_HINT)
        )
    }

    private fun sharedKeyCaption(): String = harness.manifestCodec.encode(
        RemoteFileManifest(
            fileId = "f",
            name = "a.jpg",
            folderPath = "/",
            mimeType = "image/jpeg",
            sizeBytes = 1,
            createdAt = 1,
            modifiedAt = 1
        ),
        encrypt = true,
        chatId = OLD
    )

    @Test
    fun `a new drive does not show another drive's backup`() = runBlocking {
        backUpOldDrive()

        assertEquals(AppResult.Failure(AppError.NotFound), repository.backupHint(NEW))
        assertEquals(
            AppResult.Failure(AppError.NotFound),
            repository.restore(NEW, OLD_PASSPHRASE.toCharArray())
        )
    }

    @Test
    fun `a new drive gets its own key and leaves the old backup alone`() = runBlocking {
        backUpOldDrive()
        val sharedKey = driveKeys.sharedKey()!!.copyOf()

        assertEquals(
            AppResult.Success(Unit),
            repository.createBackup(NEW, "new passphrase".toCharArray(), "new hint")
        )

        assertTrue(driveKeys.usesOwnKey(NEW))
        assertFalse(driveKeys.ownKey(NEW)!!.contentEquals(sharedKey))
        assertEquals(AppResult.Success("new hint"), repository.backupHint(NEW))
        assertEquals(AppResult.Success(OLD_HINT), repository.backupHint(OLD))
        assertTrue(driveKeys.sharedKey()!!.contentEquals(sharedKey))
        assertTrue(telegram.deleted.isEmpty())
    }

    @Test
    fun `an unmarked drive with shared key files still finds the shared backup`() = runBlocking {
        backUpOldDrive()
        val sharedKey = driveKeys.sharedKey()!!.copyOf()
        telegram.add(LEGACY, fileName = "a.jpg", caption = sharedKeyCaption())
        harness.keyStore.remove(CryptoKeys.CONTENT)

        assertEquals(AppResult.Success(OLD_HINT), repository.backupHint(LEGACY))
        assertEquals(
            AppResult.Success(true),
            repository.restore(LEGACY, OLD_PASSPHRASE.toCharArray())
        )
        assertTrue(driveKeys.sharedKey()!!.contentEquals(sharedKey))
    }

    @Test
    fun `an unmarked drive with its own backup finds it`() = runBlocking {
        backUpOldDrive()
        val blob = harness.keyBackupCodec.encode(
            ByteArray(32) { 7 },
            "drive passphrase".toCharArray(),
            "drive hint",
            ownKey = true
        )
        telegram.add(
            LEGACY,
            fileName = KeyBackupCodec.BACKUP_FILE_NAME,
            caption = "${KeyBackupRepositoryImpl.BACKUP_MARKER} ${KeyBackupRepositoryImpl.OWN_KEY_MARKER}",
            bytes = blob
        )

        assertEquals(AppResult.Success("drive hint"), repository.backupHint(LEGACY))
        assertEquals(
            AppResult.Success(true),
            repository.restore(LEGACY, "drive passphrase".toCharArray())
        )
        assertTrue(driveKeys.usesOwnKey(LEGACY))
        assertTrue(driveKeys.ownKey(LEGACY)!!.contentEquals(ByteArray(32) { 7 }))
    }

    private companion object {
        const val OLD = KeyBackupHarness.OLD
        const val LEGACY = KeyBackupHarness.LEGACY
        const val NEW = KeyBackupHarness.NEW
        const val OLD_PASSPHRASE = "old passphrase"
        const val OLD_HINT = "old hint"
    }
}
