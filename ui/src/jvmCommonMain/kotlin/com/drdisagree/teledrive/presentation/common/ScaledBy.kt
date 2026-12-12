package com.drdisagree.teledrive.presentation.common

import androidx.compose.ui.text.TextStyle

fun TextStyle.scaledBy(scale: Float): TextStyle =
    if (scale == 1f) this else copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
