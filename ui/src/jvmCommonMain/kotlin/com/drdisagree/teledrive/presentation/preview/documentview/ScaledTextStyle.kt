package com.drdisagree.teledrive.presentation.preview.documentview

import androidx.compose.ui.text.TextStyle

internal fun TextStyle.scaled(scale: Float): TextStyle =
    if (scale == 1f) this else copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
