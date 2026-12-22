package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned

fun Modifier.pointerBackground(
    enabled: Boolean,
    onClick: () -> Unit,
    onContextMenu: (Offset) -> Unit,
    onBack: (() -> Unit)?
): Modifier = if (!enabled) this else composed {
    val click by rememberUpdatedState(onClick)
    val contextMenu by rememberUpdatedState(onContextMenu)
    val back by rememberUpdatedState(onBack)
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }

    this
        .onGloballyPositioned { coordinates[0] = it }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    if (event.type != PointerEventType.Press) continue
                    val change = event.changes.firstOrNull() ?: continue

                    when {
                        event.buttons.isBackPressed -> back?.invoke()
                        change.isConsumed -> Unit
                        event.buttons.isSecondaryPressed -> {
                            change.consume()
                            val origin = coordinates[0]?.localToRoot(change.position)
                            contextMenu(origin ?: change.position)
                        }

                        event.buttons.isPrimaryPressed -> click()
                    }
                }
            }
        }
}
