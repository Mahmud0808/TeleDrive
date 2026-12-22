package com.drdisagree.teledrive.presentation.proxy.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.drdisagree.teledrive.presentation.common.imeTargetBottomInset

private const val INSET_LABEL = "keyboard"

private val InsetSpec = tween<Dp>(durationMillis = 250, easing = FastOutSlowInEasing)

/**
 * The bottom inset comes from [sheetBottomPadding], so the keyboard cannot resize the sheet in one
 * frame.
 */
internal val SheetTopInset: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)

@Composable
internal fun sheetBottomPadding(): Dp {
    val density = LocalDensity.current
    val keyboard = imeTargetBottomInset()
    val navigation = WindowInsets.navigationBars.getBottom(density)
    val target = with(density) { maxOf(keyboard, navigation).toDp() }

    val padding by animateDpAsState(
        targetValue = target,
        animationSpec = InsetSpec,
        label = INSET_LABEL
    )

    return padding
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun formSheetState(): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
)
