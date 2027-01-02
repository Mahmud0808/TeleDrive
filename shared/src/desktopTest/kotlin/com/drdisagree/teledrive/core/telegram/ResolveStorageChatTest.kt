package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.data.repository.KeyBackupHarness
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.NEW
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.OLD
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class ResolveStorageChatTest {

    private val harness = KeyBackupHarness()

    private val replacing = object : TelegramClient by unused() {
        override suspend fun ensureStorageChat(knownChatId: Long?): Long = OLD
    }

    @After
    fun tearDown() = harness.close()

    @Test
    fun `a shared drive is never swapped for a new one`() {
        harness.guests[NEW] = DriveAccess.VIEW

        assertEquals(NEW, resolve(NEW))
    }

    @Test
    fun `an own drive that is gone is replaced`() {
        assertEquals(OLD, resolve(NEW))
        assertEquals(OLD, resolve(null))
    }

    private fun resolve(stored: Long?): Long = runBlocking {
        replacing.resolveStorageChat(stored, harness.driveKeys.access)
    }
}
