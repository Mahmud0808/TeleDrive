package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.horizontalFadingEdges(state: ScrollableState, length: Dp = 32.dp): Modifier {
    val start by animateFloatAsState(if (state.canScrollBackward) 1f else 0f)
    val end by animateFloatAsState(if (state.canScrollForward) 1f else 0f)

    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()

            val edge = length.toPx().coerceAtMost(size.width / 2)
            val rtl = layoutDirection == LayoutDirection.Rtl
            val left = if (rtl) end else start
            val right = if (rtl) start else end

            if (left > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Black.copy(alpha = 1f - left), Color.Black),
                        startX = 0f,
                        endX = edge
                    ),
                    size = Size(edge, size.height),
                    blendMode = BlendMode.DstIn
                )
            }

            if (right > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Black, Color.Black.copy(alpha = 1f - right)),
                        startX = size.width - edge,
                        endX = size.width
                    ),
                    topLeft = Offset(size.width - edge, 0f),
                    size = Size(edge, size.height),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}

@Composable
fun Modifier.verticalFadingEdges(state: ScrollableState, length: Dp = 32.dp): Modifier {
    val top by animateFloatAsState(if (state.canScrollBackward) 1f else 0f)
    val bottom by animateFloatAsState(if (state.canScrollForward) 1f else 0f)

    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()

            val edge = length.toPx().coerceAtMost(size.height / 2)

            if (top > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 1f - top), Color.Black),
                        startY = 0f,
                        endY = edge
                    ),
                    size = Size(size.width, edge),
                    blendMode = BlendMode.DstIn
                )
            }

            if (bottom > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black, Color.Black.copy(alpha = 1f - bottom)),
                        startY = size.height - edge,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, size.height - edge),
                    size = Size(size.width, edge),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}
