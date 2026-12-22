package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconTooltip(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (label.isEmpty()) {
        Box(modifier) { content() }
        return
    }

    val state = rememberTooltipState()
    val haptics = LocalHapticFeedback.current

    Box(modifier) {
        TooltipBox(
            positionProvider = rememberBelowSystemBarsPosition(),
            tooltip = { PlainTooltip { Text(label) } },
            state = state,
            focusable = false,
            enableUserInput = false
        ) {
            Box(Modifier.longPressOrHoverShows(state, haptics)) { content() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun Modifier.longPressOrHoverShows(
    state: TooltipState,
    haptics: HapticFeedback
): Modifier =
    pointerInput(state, haptics) {
        coroutineScope {
            val scope = this
            var pending: Job? = null
            var shownByPress = false
            var pressedAt = Offset.Zero

            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull() ?: continue
                    val mouse = change.type == PointerType.Mouse

                    when (event.type) {
                        PointerEventType.Enter -> if (mouse) {
                            pending?.cancel()
                            pending = scope.launch {
                                delay(HOVER_DELAY_MS)
                                state.show()
                            }
                        }

                        PointerEventType.Exit -> {
                            pending?.cancel()
                            state.dismiss()
                        }

                        PointerEventType.Press -> {
                            pending?.cancel()
                            shownByPress = false
                            pressedAt = change.position

                            if (mouse) {
                                state.dismiss()
                            } else {
                                pending = scope.launch {
                                    delay(viewConfiguration.longPressTimeoutMillis)
                                    shownByPress = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    state.show()
                                }
                            }
                        }

                        PointerEventType.Move -> if (!mouse && !shownByPress) {
                            val moved = (change.position - pressedAt).getDistance()
                            if (moved > viewConfiguration.touchSlop) pending?.cancel()
                        }

                        PointerEventType.Release -> if (shownByPress) {
                            change.consume()
                            shownByPress = false
                        } else {
                            pending?.cancel()
                        }
                    }
                }
            }
        }
    }

@Composable
private fun rememberBelowSystemBarsPosition(): PopupPositionProvider {
    val density = LocalDensity.current
    val topInset = WindowInsets.safeDrawing.getTop(density)
    val spacing = with(density) { TOOLTIP_SPACING.roundToPx() }

    return remember(topInset, spacing) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val centered = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                val x = centered.coerceIn(0, maxOf(0, windowSize.width - popupContentSize.width))
                val above = anchorBounds.top - popupContentSize.height - spacing
                val y = if (above >= topInset) above else anchorBounds.bottom + spacing

                return IntOffset(x, y)
            }
        }
    }
}

private const val HOVER_DELAY_MS = 800L
private val TOOLTIP_SPACING = 4.dp
