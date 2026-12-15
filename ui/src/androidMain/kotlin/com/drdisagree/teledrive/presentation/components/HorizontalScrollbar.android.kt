package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.seanproctor.datatable.DataTableScrollState

@Composable
actual fun HorizontalScrollbar(state: ScrollState, modifier: Modifier) = Unit

@Composable
actual fun HorizontalScrollbar(state: LazyListState, modifier: Modifier) = Unit

@Composable
actual fun HorizontalScrollbar(state: DataTableScrollState, modifier: Modifier) = Unit
