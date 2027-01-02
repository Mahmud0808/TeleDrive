package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

@Composable
internal fun pickerDialogMaxHeight(): Dp {
    val windowHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }

    return (windowHeight * WINDOW_SHARE).coerceIn(min(windowHeight, ROOMY_PICKER_HEIGHT), MAX_HEIGHT)
}

internal val ROOMY_PICKER_HEIGHT = 520.dp
internal val MIN_PICKER_LIST_HEIGHT = 220.dp

private const val WINDOW_SHARE = 0.8f
private val MAX_HEIGHT = 720.dp
