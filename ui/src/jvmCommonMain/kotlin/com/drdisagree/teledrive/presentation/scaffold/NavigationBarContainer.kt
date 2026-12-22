package com.drdisagree.teledrive.presentation.scaffold

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass

@Composable
internal fun NavigationBarContainer(backdrop: GlassBackdrop?, content: @Composable () -> Unit) {
    val placement = Modifier
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = BAR_MARGIN, vertical = BAR_MARGIN)

    if (backdrop == null) {
        Surface(
            shape = RoundedCornerShape(BAR_CORNER),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            modifier = placement,
            content = content
        )
        return
    }

    Box(
        modifier = placement
            .liquidGlass(
                backdrop,
                GlassStyles.bar(BAR_CORNER, MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            .pointerInput(Unit) {}
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            content = content
        )
    }
}

private val BAR_CORNER = 32.dp
private val BAR_MARGIN = 12.dp
