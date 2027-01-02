package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.NEW
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.UserPreferences
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveEditGuardTest {

    private val harness = KeyBackupHarness()
    private val settings = FakeSettings(UserPreferences(storageChatId = NEW))
    private val guard = DriveEditGuard(ActiveChannel(settings), harness.driveKeys)

    @After
    fun tearDown() = harness.close()

    @Test
    fun `an own drive can be edited`() {
        assertEquals(AppResult.Success(Unit), edit())
    }

    @Test
    fun `a view only drive refuses changes`() {
        harness.guests[NEW] = DriveAccess.VIEW

        assertEquals(AppResult.Failure(AppError.DriveNotEditable), edit())
    }

    @Test
    fun `an editor can change files once the drive is unlocked`() {
        harness.guests[NEW] = DriveAccess.EDIT
        harness.shared += NEW

        assertFalse(guard.allowsEditing(NEW))

        harness.keyStore[harness.driveKeys.ownAlias(NEW)] = ByteArray(1)
        assertTrue(guard.allowsEditing(NEW))
    }

    private fun edit(): AppResult<Unit> = runBlocking { guard.edit { AppResult.Success(Unit) } }
}
