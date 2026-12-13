package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun GlassToolbarTitle(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    GlassToolbarItem(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = TITLE_PADDING),
        content = content
    )
}

private val TITLE_PADDING = 24.dp
