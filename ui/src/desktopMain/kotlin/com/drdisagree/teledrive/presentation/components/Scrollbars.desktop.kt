package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.HorizontalScrollbar as FoundationHorizontalScrollbar
import androidx.compose.foundation.VerticalScrollbar as FoundationVerticalScrollbar

@Composable
actual fun BoxScope.VerticalScrollbar(state: ScrollState, padding: PaddingValues) =
    VerticalOverlay(rememberScrollbarAdapter(state), padding)

@Composable
actual fun BoxScope.VerticalScrollbar(state: LazyListState, padding: PaddingValues) =
    VerticalOverlay(rememberScrollbarAdapter(state), padding)

@Composable
actual fun BoxScope.VerticalScrollbar(state: LazyGridState, padding: PaddingValues) =
    VerticalOverlay(rememberScrollbarAdapter(state), padding)

@Composable
actual fun HorizontalScrollbar(state: ScrollState, modifier: Modifier) {
    if (state.canScrollForward || state.canScrollBackward) {
        HorizontalBar(rememberScrollbarAdapter(state), modifier)
    }
}

@Composable
actual fun HorizontalScrollbar(state: LazyListState, modifier: Modifier) {
    if (state.canScrollForward || state.canScrollBackward) {
        HorizontalBar(rememberScrollbarAdapter(state), modifier)
    }
}

@Composable
private fun BoxScope.VerticalOverlay(adapter: ScrollbarAdapter, padding: PaddingValues) {
    Box(
        modifier = Modifier.matchParentSize().padding(padding),
        contentAlignment = Alignment.CenterEnd
    ) {
        FoundationVerticalScrollbar(
            adapter = adapter,
            modifier = Modifier.fillMaxHeight().padding(EDGE_PADDING),
            style = scrollbarStyle()
        )
    }
}

@Composable
private fun HorizontalBar(adapter: ScrollbarAdapter, modifier: Modifier) {
    FoundationHorizontalScrollbar(
        adapter = adapter,
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = EDGE_PADDING),
        style = scrollbarStyle()
    )
}

@Composable
private fun scrollbarStyle(): ScrollbarStyle {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    return ScrollbarStyle(
        minimalHeight = 48.dp,
        thickness = 6.dp,
        shape = RoundedCornerShape(50),
        hoverDurationMillis = 200,
        unhoverColor = color.copy(alpha = 0.35f),
        hoverColor = color.copy(alpha = 0.7f)
    )
}

private val EDGE_PADDING = 2.dp
