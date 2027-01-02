package com.drdisagree.teledrive.core.security

import com.drdisagree.teledrive.data.repository.FakeSettings
import com.drdisagree.teledrive.domain.model.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenLockTest {

    private val settings = FakeSettings(UserPreferences(hiddenLockEnabled = true))
    private val lock = AppLockManager(settings)

    private suspend fun isLocked() = lock.hiddenLocked.first()

    @Test
    fun `hidden asks once and stays open until the app is left`() = runBlocking {
        assertTrue(isLocked())

        lock.unlockHidden()
        assertFalse(isLocked())

        lock.onAppStopped()
        lock.onAppStarted()
        assertTrue(isLocked())
    }

    @Test
    fun `unlocking the app does not unlock hidden`() = runBlocking {
        lock.lockNow()
        lock.unlock()

        assertTrue(isLocked())
    }

    @Test
    fun `locking the app also locks hidden`() = runBlocking {
        lock.unlockHidden()
        lock.lockNow()

        assertTrue(isLocked())
    }

    @Test
    fun `hidden is open while the setting is off and asks as soon as it is turned on`() = runBlocking {
        settings.update { it.copy(hiddenLockEnabled = false) }
        assertFalse(isLocked())

        settings.update { it.copy(hiddenLockEnabled = true) }
        assertTrue(isLocked())
    }

    @Test
    fun `hidden counts as visible until its last screen is gone`() = runBlocking {
        lock.onHiddenScreenChanged(true)
        lock.onHiddenScreenChanged(true)
        lock.onHiddenScreenChanged(false)
        assertTrue(lock.protectedHiddenVisible.first())

        lock.onHiddenScreenChanged(false)
        assertFalse(lock.protectedHiddenVisible.first())
    }
}
