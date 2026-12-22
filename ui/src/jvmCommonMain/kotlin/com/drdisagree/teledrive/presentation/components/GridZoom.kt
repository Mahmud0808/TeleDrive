package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput

fun Modifier.pinchZoom(onZoomIn: () -> Unit, onZoomOut: () -> Unit): Modifier =
    wheelZoom(onZoomIn, onZoomOut).pointerInput(onZoomIn, onZoomOut) {
        awaitEachGesture {
            var accumulated = 1f
            var multitouch = false

            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.count { it.pressed }

                if (pressed >= 2) {
                    multitouch = true
                    accumulated *= event.calculateZoom()
                    when {
                        accumulated >= STEP_THRESHOLD -> {
                            onZoomIn()
                            accumulated = 1f
                        }

                        accumulated <= 1f / STEP_THRESHOLD -> {
                            onZoomOut()
                            accumulated = 1f
                        }
                    }
                }

                if (multitouch) event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }

private fun Modifier.wheelZoom(onZoomIn: () -> Unit, onZoomOut: () -> Unit): Modifier =
    pointerInput(onZoomIn, onZoomOut) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type != PointerEventType.Scroll) continue
                if (!event.keyboardModifiers.isCtrlPressed) continue
                val delta = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                when {
                    delta < 0f -> onZoomIn()
                    delta > 0f -> onZoomOut()
                }

                event.changes.forEach { it.consume() }
            }
        }
    }

private const val STEP_THRESHOLD = 1.3f
