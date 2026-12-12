package com.drdisagree.teledrive.core.security

import com.drdisagree.teledrive.core.crypto.PassphraseKdf
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.security.MessageDigest
import kotlin.io.encoding.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Local UI lock. A short PIN does not encrypt the drive or protect against offline guessing. */
class HiddenPinManager(
    private val settingsRepository: SettingsRepository,
    private val passphraseKdf: PassphraseKdf,
    private val dispatchers: DispatcherProvider
) {

    private val mutex = Mutex()
    // Each lock creates a distinct session, even when a PIN check is still in progress.
    private class Session(val salt: String? = null)
    private val session = MutableStateFlow(Session())

    val open = combine(settingsRepository.preferences, session) { prefs, grant ->
        (prefs.hiddenPinHash == null && prefs.hiddenPinSalt == null) ||
                (grant.salt != null && grant.salt == prefs.hiddenPinSalt)
    }.distinctUntilChanged()

    suspend fun unlock(pin: CharArray): Boolean = mutex.withLock {
        val before = session.value
        val salt = settingsRepository.preferences.first().hiddenPinSalt
        if (!verify(pin) || salt == null) return false
        session.compareAndSet(before, Session(salt))
    }

    suspend fun isPinSet(): Boolean {
        val prefs = settingsRepository.preferences.first()
        return prefs.hiddenPinHash != null || prefs.hiddenPinSalt != null
    }

    suspend fun verify(pin: CharArray): Boolean {
        try {
            val prefs = settingsRepository.preferences.first()
            val storedHash = prefs.hiddenPinHash?.let { decode(it) } ?: return false
            val salt = prefs.hiddenPinSalt?.let { decode(it) } ?: return false
            return MessageDigest.isEqual(storedHash, derive(pin, salt))
        } finally {
            pin.fill('\u0000')
        }
    }

    /**
     * Sets the PIN for the first time, or changes it when [currentPin] matches the stored one.
     * A PIN is [MIN_PIN_LENGTH]..[MAX_PIN_LENGTH] digits. False when the current PIN is wrong
     * or the new PIN is not a PIN.
     */
    suspend fun setPin(currentPin: CharArray?, newPin: CharArray): Boolean = mutex.withLock {
        try {
            if (!isPin(newPin)) return false
            if (isPinSet()) {
                val current = currentPin ?: return false
                if (!verify(current)) return false
            }
            val salt = passphraseKdf.newSalt()
            val hash = derive(newPin, salt)
            settingsRepository.update {
                it.copy(hiddenPinSalt = Base64.encode(salt), hiddenPinHash = Base64.encode(hash))
            }
            lockNow()
            return true
        } finally {
            currentPin?.fill('\u0000')
            newPin.fill('\u0000')
        }
    }

    /** Removes the PIN; false when [currentPin] does not match the stored one. */
    suspend fun removePin(currentPin: CharArray): Boolean = mutex.withLock {
        if (!verify(currentPin)) return false
        lockNow()
        settingsRepository.update { it.copy(hiddenPinSalt = null, hiddenPinHash = null) }
        return true
    }

    fun lockNow() {
        session.value = Session()
    }

    private suspend fun derive(pin: CharArray, salt: ByteArray): ByteArray =
        withContext(dispatchers.default) {
            try {
                passphraseKdf.deriveKey(pin, salt)
            } finally {
                pin.fill('\u0000')
            }
        }

    private fun decode(value: String): ByteArray? =
        runCatching { Base64.decode(value) }.getOrNull()

    private fun isPin(pin: CharArray): Boolean =
        pin.size in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all { it.isDigit() }

    companion object {
        const val MIN_PIN_LENGTH = 4
        const val MAX_PIN_LENGTH = 8
    }
}
