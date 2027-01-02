package com.drdisagree.teledrive.core.security

import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/** Owns only the locked state; biometric verification happens in the UI layer. */
class AppLockManager(
    private val settingsRepository: SettingsRepository
) {

    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private val hiddenUnlocked = MutableStateFlow(false)
    private val hiddenScreens = MutableStateFlow(0)

    val hiddenLocked: Flow<Boolean> =
        combine(settingsRepository.preferences, hiddenUnlocked) { prefs, unlocked ->
            prefs.hiddenLockEnabled && !unlocked
        }.distinctUntilChanged()

    val protectedHiddenVisible: Flow<Boolean> =
        combine(settingsRepository.preferences, hiddenScreens) { prefs, screens ->
            prefs.hiddenLockEnabled && screens > 0
        }.distinctUntilChanged()

    private var backgroundedAt: Long? = null
    private var initialized = false

    suspend fun onAppStarted() {
        val prefs = settingsRepository.preferences.first()

        if (!prefs.appLockEnabled) {
            _locked.value = false
            return
        }

        if (!initialized) {
            initialized = true
            _locked.value = true
            return
        }

        val elapsedMinutes = backgroundedAt?.let {
            (System.nanoTime() / 1_000_000 - it) / 60_000
        }

        if (elapsedMinutes != null && elapsedMinutes >= prefs.autoLockTimeoutMinutes) {
            _locked.value = true
        }
    }

    fun onAppStopped() {
        backgroundedAt = System.nanoTime() / 1_000_000
        hiddenUnlocked.value = false
    }

    fun unlock() {
        _locked.value = false
        backgroundedAt = null
    }

    fun lockNow() {
        _locked.value = true
        hiddenUnlocked.value = false
    }

    fun unlockHidden() {
        hiddenUnlocked.value = true
    }

    fun onHiddenScreenChanged(visible: Boolean) {
        hiddenScreens.update { if (visible) it + 1 else it - 1 }
    }
}
