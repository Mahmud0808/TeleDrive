package com.drdisagree.teledrive.presentation.preview

import android.view.KeyEvent

enum class RemoteAction { TOGGLE_PLAY, PLAY, PAUSE, SEEK_BACK, SEEK_FORWARD, SHOW_CONTROLS }

object RemoteKeys {

    fun playerAction(keyCode: Int, controlsVisible: Boolean): RemoteAction? =
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK -> RemoteAction.TOGGLE_PLAY

            KeyEvent.KEYCODE_MEDIA_PLAY -> RemoteAction.PLAY
            KeyEvent.KEYCODE_MEDIA_PAUSE -> RemoteAction.PAUSE
            KeyEvent.KEYCODE_MEDIA_REWIND -> RemoteAction.SEEK_BACK
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> RemoteAction.SEEK_FORWARD
            else -> if (controlsVisible) null else hiddenControlsAction(keyCode)
        }

    fun isSelect(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                keyCode == KeyEvent.KEYCODE_ENTER ||
                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER

    private fun hiddenControlsAction(keyCode: Int): RemoteAction? = when {
        keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> RemoteAction.SEEK_BACK
        keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> RemoteAction.SEEK_FORWARD
        keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                isSelect(keyCode) -> RemoteAction.SHOW_CONTROLS

        else -> null
    }
}
