package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties

@Composable
fun Modifier.enterFromSideOnly(): Modifier {
    if (!LocalFocusRing.current) return this

    val appHasFocus = LocalAppHasFocus.current

    return focusProperties {
        onEnter = {
            val vertical = requestedFocusDirection == FocusDirection.Up ||
                    requestedFocusDirection == FocusDirection.Down
            if (vertical && appHasFocus.value) {
                cancelFocusChange()
            }
        }
    }.focusGroup()
}
