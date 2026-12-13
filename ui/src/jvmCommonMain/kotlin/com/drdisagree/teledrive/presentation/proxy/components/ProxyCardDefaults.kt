package com.drdisagree.teledrive.presentation.proxy.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color

internal const val COLOR_LABEL = "container"

internal val ColorSpec = tween<Color>(durationMillis = 250, easing = FastOutSlowInEasing)
