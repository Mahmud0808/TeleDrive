package com.drdisagree.teledrive.presentation.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

class SettingsSearchTarget(
    val title: String,
    val topClearance: Dp,
    val bottomClearance: Dp,
    private val isPending: () -> Boolean,
    private val markDone: () -> Unit
) {
    fun claim(): Boolean {
        if (!isPending()) return false
        markDone()
        return true
    }
}

val LocalSettingsSearchTarget = compositionLocalOf<SettingsSearchTarget?> { null }

@Composable
fun rememberSettingsSearchTargetState(
    targetTitle: String?,
    topClearance: Dp,
    bottomClearance: Dp
): SettingsSearchTarget? {
    var pending by rememberSaveable(targetTitle) { mutableStateOf(targetTitle != null) }

    return remember(targetTitle, topClearance, bottomClearance) {
        targetTitle?.let { title ->
            SettingsSearchTarget(
                title = title,
                topClearance = topClearance,
                bottomClearance = bottomClearance,
                isPending = { pending },
                markDone = { pending = false }
            )
        }
    }
}

@Composable
internal fun Modifier.settingsSearchTarget(title: String, shape: Shape = RectangleShape): Modifier {
    val target = LocalSettingsSearchTarget.current
    if (target == null || target.title != title) return this

    val requester = remember(target.title) { BringIntoViewRequester() }
    val density = LocalDensity.current
    val color = MaterialTheme.colorScheme.primary
    val highlight = remember(target.title) { Animatable(0f) }
    var size by remember(target.title) { mutableStateOf(IntSize.Zero) }
    var found by remember(target.title) { mutableStateOf(false) }

    LaunchedEffect(target.title, size) {
        if (size.height == 0) return@LaunchedEffect
        withFrameNanos {}
        if (!target.claim()) return@LaunchedEffect

        found = true
        val topPx = with(density) { target.topClearance.toPx() }
        val bottomPx = with(density) { target.bottomClearance.toPx() }
        requester.bringIntoView(
            Rect(
                left = 0f,
                top = -topPx,
                right = size.width.toFloat(),
                bottom = size.height + bottomPx
            )
        )
    }

    LaunchedEffect(found) {
        if (!found) return@LaunchedEffect

        delay(HIGHLIGHT_DELAY_MS.milliseconds)
        repeat(HIGHLIGHT_PULSES) {
            highlight.animateTo(HIGHLIGHT_ALPHA, tween(HIGHLIGHT_IN_MS))
            highlight.animateTo(0f, tween(HIGHLIGHT_OUT_MS))
        }
    }

    return this
        .bringIntoViewRequester(requester)
        .onSizeChanged { size = it }
        .drawBehind {
            drawOutline(
                outline = shape.createOutline(this.size, layoutDirection, this),
                color = color,
                alpha = highlight.value
            )
        }
}

private const val HIGHLIGHT_DELAY_MS = 250L
private const val HIGHLIGHT_PULSES = 2
private const val HIGHLIGHT_IN_MS = 250
private const val HIGHLIGHT_OUT_MS = 650
private const val HIGHLIGHT_ALPHA = 0.24f
