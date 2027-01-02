package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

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
internal fun Modifier.settingsSearchTarget(title: String): Modifier {
    val target = LocalSettingsSearchTarget.current
    if (target == null || target.title != title) return this

    val requester = remember(target.title) { BringIntoViewRequester() }
    val density = LocalDensity.current
    var size by remember(target.title) { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(target.title, size) {
        if (size.height == 0) return@LaunchedEffect
        withFrameNanos {}
        if (!target.claim()) return@LaunchedEffect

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

    return this
        .bringIntoViewRequester(requester)
        .onSizeChanged { size = it }
}
