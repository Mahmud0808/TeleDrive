package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.seanproctor.datatable.DataTableScrollState
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.HorizontalScrollbar as FoundationHorizontalScrollbar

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
actual fun HorizontalScrollbar(state: DataTableScrollState, modifier: Modifier) {
    if (state.canScrollForward || state.canScrollBackward) {
        HorizontalBar(remember(state) { DataTableScrollbarAdapter(state) }, modifier)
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
