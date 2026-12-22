package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

fun Modifier.wheelToHorizontalScroll(state: ScrollableState): Modifier =
    pointerInput(state) {
        val step = 48.dp.toPx()

        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type != PointerEventType.Scroll) continue
                val change = event.changes.firstOrNull() ?: continue
                val delta = change.scrollDelta
                if (delta.x != 0f || delta.y == 0f) continue
                val canMove = if (delta.y > 0f) state.canScrollForward else state.canScrollBackward
                if (!canMove) continue

                state.dispatchRawDelta(delta.y * step)
                change.consume()
            }
        }
    }
