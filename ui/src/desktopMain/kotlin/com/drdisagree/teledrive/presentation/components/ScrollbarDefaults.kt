package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

@Composable
internal fun scrollbarStyle(): ScrollbarStyle {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    return ScrollbarStyle(
        minimalHeight = 48.dp,
        thickness = 6.dp,
        shape = RoundedCornerShape(50),
        hoverDurationMillis = 200,
        unhoverColor = color.copy(alpha = 0.35f),
        hoverColor = color.copy(alpha = 0.7f)
    )
}

internal val EDGE_PADDING = 2.dp
