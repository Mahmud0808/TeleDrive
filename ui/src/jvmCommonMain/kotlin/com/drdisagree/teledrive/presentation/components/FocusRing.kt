package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.onFocusedBoundsChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp

val LocalFocusRing = staticCompositionLocalOf { false }

val LocalAppHasFocus = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(false) }

@Composable
fun FocusRingHost(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = if (LocalFocusRing.current) modifier.focusRing() else modifier,
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.focusRing(): Modifier {
    var area by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var ring by remember { mutableStateOf<Rect?>(null) }
    return this
        .onGloballyPositioned { area = it }
        .onFocusedBoundsChanged { target ->
            val host = area
            ring = if (host != null && host.isAttached && target?.isAttached == true) {
                host.localBoundingBoxOf(target)
            } else {
                null
            }
        }
        .drawWithContent {
            drawContent()
            ring?.let { drawFocusRing(it) }
        }
}

private fun DrawScope.drawFocusRing(bounds: Rect) {
    if (bounds.width <= 0f || bounds.height <= 0f) return
    if (bounds.width >= size.width && bounds.height >= size.height) return
    val ring = RING_WIDTH.toPx()
    val edge = EDGE_WIDTH.toPx()
    val half = ring / 2 + edge
    val grown = bounds.inflate(RING_GAP.toPx() + ring / 2)
    val outer = Rect(
        left = grown.left.coerceAtLeast(half),
        top = grown.top.coerceAtLeast(half),
        right = grown.right.coerceAtMost(size.width - half),
        bottom = grown.bottom.coerceAtMost(size.height - half)
    )
    val radius = CornerRadius(minOf(outer.height / 2, MAX_RADIUS.toPx()))
    val topLeft = Offset(outer.left, outer.top)
    val size = Size(outer.width, outer.height)
    drawRoundRect(EdgeColor, topLeft, size, radius, Stroke(width = ring + edge * 2))
    drawRoundRect(RingColor, topLeft, size, radius, Stroke(width = ring))
}

private val RingColor = Color.White
private val EdgeColor = Color.Black.copy(alpha = 0.6f)
private val RING_WIDTH = 3.dp
private val EDGE_WIDTH = 1.5.dp
private val RING_GAP = 2.dp
private val MAX_RADIUS = 20.dp

@Composable
fun Modifier.dpadExit(): Modifier {
    if (!LocalFocusRing.current) return this
    val focusManager = LocalFocusManager.current
    return onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val direction = when (event.key) {
            Key.DirectionUp -> FocusDirection.Up
            Key.DirectionDown -> FocusDirection.Down
            else -> return@onPreviewKeyEvent false
        }
        focusManager.moveFocus(direction)
    }
}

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
