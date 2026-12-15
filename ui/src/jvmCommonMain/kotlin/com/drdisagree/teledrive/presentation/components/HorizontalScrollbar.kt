package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.seanproctor.datatable.DataTableScrollState

@Composable
expect fun HorizontalScrollbar(state: ScrollState, modifier: Modifier = Modifier)

@Composable
expect fun HorizontalScrollbar(state: LazyListState, modifier: Modifier = Modifier)

@Composable
expect fun HorizontalScrollbar(state: DataTableScrollState, modifier: Modifier = Modifier)
