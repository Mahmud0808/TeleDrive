package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun BoxScope.VerticalScrollbar(state: ScrollState, padding: PaddingValues) = Unit

@Composable
actual fun BoxScope.VerticalScrollbar(state: LazyListState, padding: PaddingValues) = Unit

@Composable
actual fun BoxScope.VerticalScrollbar(state: LazyGridState, padding: PaddingValues) = Unit

@Composable
actual fun HorizontalScrollbar(state: ScrollState, modifier: Modifier) = Unit

@Composable
actual fun HorizontalScrollbar(state: LazyListState, modifier: Modifier) = Unit
