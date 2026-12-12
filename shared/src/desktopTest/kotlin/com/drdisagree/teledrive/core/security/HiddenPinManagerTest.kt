package com.drdisagree.teledrive.core.security

import com.drdisagree.teledrive.core.crypto.PassphraseKdf
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.data.repository.FakeSettings
import com.drdisagree.teledrive.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenPinManagerTest {

    private val settings = FakeSettings(UserPreferences())
    private val manager = HiddenPinManager(
        settingsRepository = settings,
        passphraseKdf = PassphraseKdf(),
        dispatchers = object : DispatcherProvider {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
        }
    )

    @Test
    fun `no PIN is set initially and nothing verifies`() = runBlocking {
        assertFalse(manager.isPinSet())
        assertFalse(manager.verify("1234".toCharArray()))
    }

    @Test
    fun `setting a PIN stores only a hash and the PIN verifies`() = runBlocking {
        assertTrue(manager.setPin(null, "1234".toCharArray()))
        assertTrue(manager.isPinSet())

        val prefs = settings.preferences.first()
        assertNotNull(prefs.hiddenPinSalt)
        assertNotNull(prefs.hiddenPinHash)
        assertNotEquals("1234", prefs.hiddenPinHash)

        assertTrue(manager.verify("1234".toCharArray()))
        assertFalse(manager.verify("0000".toCharArray()))
    }

    @Test
    fun `changing the PIN requires the current one`() = runBlocking {
        manager.setPin(null, "1234".toCharArray())

        assertFalse(manager.setPin("0000".toCharArray(), "5678".toCharArray()))
        assertTrue(manager.verify("1234".toCharArray()))

        assertTrue(manager.setPin("1234".toCharArray(), "5678".toCharArray()))
        assertFalse(manager.verify("1234".toCharArray()))
        assertTrue(manager.verify("5678".toCharArray()))
    }

    @Test
    fun `removing the PIN requires the current one`() = runBlocking {
        manager.setPin(null, "1234".toCharArray())

        assertFalse(manager.removePin("0000".toCharArray()))
        assertTrue(manager.isPinSet())

        assertTrue(manager.removePin("1234".toCharArray()))
        assertFalse(manager.isPinSet())
    }

    @Test
    fun `a PIN outside four to eight digits is rejected`() = runBlocking {
        assertFalse(manager.setPin(null, "123".toCharArray()))
        assertFalse(manager.setPin(null, "123456789".toCharArray()))
        assertFalse(manager.setPin(null, "abcd".toCharArray()))
        assertFalse(manager.isPinSet())
    }

    @Test
    fun `set change relock and remove update access in the same process`() = runBlocking {
        assertTrue(manager.open.first())
        assertTrue(manager.setPin(null, "1234".toCharArray()))
        assertFalse(manager.open.first())
        assertTrue(manager.unlock("1234".toCharArray()))
        assertTrue(manager.open.first())
        assertTrue(manager.setPin("1234".toCharArray(), "5678".toCharArray()))
        assertFalse(manager.open.first())
        assertFalse(manager.unlock("1234".toCharArray()))
        assertTrue(manager.unlock("5678".toCharArray()))
        assertTrue(manager.open.first())
        manager.lockNow()
        assertFalse(manager.open.first())
        assertTrue(manager.removePin("5678".toCharArray()))
        assertTrue(manager.open.first())
    }

    @Test
    fun `leaving during verification invalidates that unlock`() = runBlocking {
        manager.setPin(null, "1234".toCharArray())
        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            manager.unlock("1234".toCharArray())
        }
        manager.lockNow()
        assertFalse(pending.await())
        assertFalse(manager.open.first())
    }
}
