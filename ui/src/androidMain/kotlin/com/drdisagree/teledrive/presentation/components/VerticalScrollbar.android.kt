package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import com.seanproctor.datatable.DataTableScrollState

@Composable
actual fun BoxScope.VerticalScrollbar(state: ScrollState, padding: PaddingValues) = Unit

@Composable
actual fun BoxScope.VerticalScrollbar(state: LazyListState, padding: PaddingValues) = Unit

@Composable
actual fun BoxScope.VerticalScrollbar(state: LazyGridState, padding: PaddingValues) = Unit

@Composable
actual fun BoxScope.VerticalScrollbar(state: DataTableScrollState, padding: PaddingValues) = Unit
