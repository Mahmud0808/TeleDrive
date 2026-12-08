package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

fun Modifier.glassFade(backdrop: GlassBackdrop, background: Color): Modifier =
    this then GlassFadeElement(backdrop, background)
