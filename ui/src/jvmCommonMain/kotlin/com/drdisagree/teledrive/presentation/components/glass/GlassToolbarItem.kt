package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GlassToolbarItem(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    minSize: Dp = PILL_SIZE,
    content: @Composable () -> Unit
) {
    val backdrop = LocalGlassBackdrop.current
    if (backdrop == null) {
        content()
        return
    }
    Box(
        modifier = modifier
            .padding(horizontal = PILL_GAP / 2)
            .heightIn(min = minSize)
            .widthIn(min = minSize)
            .liquidGlass(backdrop, GlassStyles.toolbarButton())
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun GlassToolbarTitle(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    GlassToolbarItem(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = TITLE_PADDING),
        content = content
    )
}

private val PILL_SIZE = 46.dp
private val PILL_GAP = 7.dp
private val TITLE_PADDING = 24.dp
