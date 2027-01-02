package com.drdisagree.teledrive.presentation.applock

import androidx.compose.runtime.compositionLocalOf

class HiddenLock(
    val locked: Boolean,
    val onUnlock: () -> Unit,
    val onScreenChanged: (visible: Boolean) -> Unit
)

val LocalHiddenLock = compositionLocalOf {
    HiddenLock(locked = false, onUnlock = {}, onScreenChanged = {})
}
