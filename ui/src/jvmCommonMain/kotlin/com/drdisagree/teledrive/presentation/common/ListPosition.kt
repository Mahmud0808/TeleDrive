package com.drdisagree.teledrive.presentation.common

import androidx.lifecycle.SavedStateHandle

/**
 * Held in saved state: some devices destroy the activity behind the player, which would reset the
 * list to the top.
 */
class ListPosition(private val state: SavedStateHandle) {

    val index: Int get() = state[KEY_INDEX] ?: 0
    val offset: Int get() = state[KEY_OFFSET] ?: 0

    fun remember(index: Int, offset: Int) {
        state[KEY_INDEX] = index
        state[KEY_OFFSET] = offset
    }

    private companion object {
        const val KEY_INDEX = "list-index"
        const val KEY_OFFSET = "list-offset"
    }
}
