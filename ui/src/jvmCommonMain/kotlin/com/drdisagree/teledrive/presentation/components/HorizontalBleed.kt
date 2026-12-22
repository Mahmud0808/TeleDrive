package com.drdisagree.teledrive.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset

fun Modifier.horizontalBleed(amount: Dp): Modifier = layout { measurable, constraints ->
    val bleed = amount.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = bleed * 2))

    layout((placeable.width - bleed * 2).coerceAtLeast(0), placeable.height) {
        placeable.place(-bleed, 0)
    }
}
