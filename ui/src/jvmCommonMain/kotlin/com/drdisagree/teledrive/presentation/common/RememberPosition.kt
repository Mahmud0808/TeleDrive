package com.drdisagree.teledrive.presentation.common

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow

/**
 * Each new page is another chance to reach a deep position, and scrolling to the end asks Paging
 * for the next one.
 */
@Composable
fun LazyGridState.rememberPosition(position: ListPosition, itemCount: Int) {
    var restored by remember { mutableStateOf(false) }

    LaunchedEffect(this, itemCount, restored) {
        if (restored || itemCount == 0) return@LaunchedEffect

        val target = position.index
        if (target == 0 && position.offset == 0) {
            restored = true
            return@LaunchedEffect
        }

        scrollToItem(minOf(target, itemCount - 1), position.offset)
        if (itemCount > target) restored = true
    }

    LaunchedEffect(this) {
        snapshotFlow { firstVisibleItemIndex to firstVisibleItemScrollOffset }
            .collect { (index, offset) -> if (restored) position.remember(index, offset) }
    }
}

@Composable
fun LazyListState.rememberPosition(position: ListPosition, itemCount: Int) {
    var restored by remember { mutableStateOf(false) }

    LaunchedEffect(this, itemCount, restored) {
        if (restored || itemCount == 0) return@LaunchedEffect

        val target = position.index
        if (target == 0 && position.offset == 0) {
            restored = true
            return@LaunchedEffect
        }

        scrollToItem(minOf(target, itemCount - 1), position.offset)
        if (itemCount > target) restored = true
    }

    LaunchedEffect(this) {
        snapshotFlow { firstVisibleItemIndex to firstVisibleItemScrollOffset }
            .collect { (index, offset) -> if (restored) position.remember(index, offset) }
    }
}
