package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

@Immutable
data class GlassStyle(
    val cornerRadius: Dp?,
    val tint: Color,
    val rimTopWidth: Dp,
    val rimBottomWidth: Dp,
    val rimTopColor: Color,
    val rimBottomColor: Color,
    val shadowColor: Color,
    val shadowRadius: Dp,
    val shadowOffsetY: Dp
)
