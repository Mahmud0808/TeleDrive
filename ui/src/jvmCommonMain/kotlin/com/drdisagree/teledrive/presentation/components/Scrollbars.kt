package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun BoxScope.VerticalScrollbar(state: ScrollState, padding: PaddingValues = PaddingValues())

@Composable
expect fun BoxScope.VerticalScrollbar(state: LazyListState, padding: PaddingValues = PaddingValues())

@Composable
expect fun BoxScope.VerticalScrollbar(state: LazyGridState, padding: PaddingValues = PaddingValues())

@Composable
expect fun HorizontalScrollbar(state: ScrollState, modifier: Modifier = Modifier)

@Composable
expect fun HorizontalScrollbar(state: LazyListState, modifier: Modifier = Modifier)
