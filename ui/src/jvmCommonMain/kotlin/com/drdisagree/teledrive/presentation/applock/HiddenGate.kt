package com.drdisagree.teledrive.presentation.applock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.lock_hidden_prompt_title
import com.drdisagree.teledrive.resources.lock_hidden_screen_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HiddenGate(isHidden: () -> Boolean, content: @Composable () -> Unit) {
    val hidden = rememberSaveable { isHidden() }

    if (!hidden) {
        content()
        return
    }

    val lock = LocalHiddenLock.current
    val contentState = rememberSaveableStateHolder()

    if (lock.locked) {
        LockScreen(
            title = stringResource(Res.string.lock_hidden_screen_title),
            promptTitle = stringResource(Res.string.lock_hidden_prompt_title),
            onUnlocked = lock.onUnlock
        )
    } else {
        contentState.SaveableStateProvider(CONTENT_KEY) { content() }

        DisposableEffect(Unit) {
            lock.onScreenChanged(true)
            onDispose { lock.onScreenChanged(false) }
        }
    }
}

private const val CONTENT_KEY = "content"
