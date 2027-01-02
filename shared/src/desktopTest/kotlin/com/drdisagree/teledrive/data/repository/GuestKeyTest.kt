package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.NEW
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.OLD
import com.drdisagree.teledrive.domain.model.DriveAccess
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuestKeyTest {

    private val harness = KeyBackupHarness()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `unlocking a shared drive keeps the key of the own drives`() = runBlocking {
        val ownKey = ByteArray(KEY_BYTES) { OWN_KEY_BYTE }
        harness.keyStore[CryptoKeys.CONTENT] = ownKey
        harness.guests[NEW] = DriveAccess.VIEW
        harness.addBackup(NEW, hint = "")

        val result = harness.repository.restore(NEW, harness.passphrase())

        assertTrue("$result", result is AppResult.Success)
        assertArrayEquals(ownKey, harness.keyStore[CryptoKeys.CONTENT])
        assertNotNull(harness.keyStore[harness.driveKeys.ownAlias(NEW)])
    }

    @Test
    fun `a shared drive never uses a key backup from another drive`() = runBlocking {
        harness.guests[NEW] = DriveAccess.VIEW
        harness.addBackup(OLD, hint = "")

        val result = harness.repository.restore(NEW, harness.passphrase())

        assertTrue("$result", result is AppResult.Failure)
    }

    @Test
    fun `a guest cannot replace the key backup`() = runBlocking {
        harness.guests[NEW] = DriveAccess.EDIT

        val result = harness.repository.createBackup(NEW, harness.passphrase(), "")

        assertEquals(AppResult.Failure(AppError.DriveNotOwned), result)
    }

    private companion object {
        const val KEY_BYTES = 32
        const val OWN_KEY_BYTE: Byte = 9
    }
}
