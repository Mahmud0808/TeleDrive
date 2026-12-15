package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.seanproctor.datatable.DataTableScrollState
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
actual fun BoxScope.VerticalScrollbar(state: DataTableScrollState, padding: PaddingValues) {
    if (state.canScrollForward || state.canScrollBackward) {
        VerticalOverlay(remember(state) { DataTableScrollbarAdapter(state) }, padding)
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
