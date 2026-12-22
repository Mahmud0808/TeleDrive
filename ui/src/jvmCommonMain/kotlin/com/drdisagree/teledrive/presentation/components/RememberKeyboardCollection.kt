package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop

@Composable
fun rememberKeyboardCollection(
    state: LazyGridState,
    columns: Int,
    isItem: (Int) -> Boolean = { true }
): KeyboardCollectionState {
    val scope = rememberCoroutineScope()
    val currentIsItem by rememberUpdatedState(isItem)
    val currentState = rememberSaveable(state) { mutableIntStateOf(0) }

    return remember(state) {
        KeyboardCollectionState(
            currentState = currentState,
            scope = scope,
            cells = {
                state.layoutInfo.visibleItemsInfo.map {
                    CollectionCell(it.index, it.row, it.column, it.offset.y, it.size.height)
                }
            },
            viewportHeight = { state.layoutInfo.viewportSize.height },
            totalCount = { state.layoutInfo.totalItemsCount },
            reveal = { state.scrollToItem(it) },
            scrollBy = { state.scrollBy(it) }
        )
    }.also {
        it.columns = columns
        it.isItem = { index -> currentIsItem(index) }
        it.exitAtEdges = LocalFocusRing.current
        RestoreFocusOnChange(it) { state.layoutInfo.totalItemsCount }
    }
}

@Composable
fun rememberKeyboardCollection(
    state: LazyListState,
    horizontal: Boolean = false,
    isItem: (Int) -> Boolean = { true }
): KeyboardCollectionState {
    val scope = rememberCoroutineScope()
    val currentIsItem by rememberUpdatedState(isItem)
    val currentState = rememberSaveable(state) { mutableIntStateOf(0) }

    return remember(state, horizontal) {
        KeyboardCollectionState(
            currentState = currentState,
            scope = scope,
            cells = {
                state.layoutInfo.visibleItemsInfo.map {
                    if (horizontal) {
                        CollectionCell(it.index, 0, it.index, 0, it.size)
                    } else {
                        CollectionCell(it.index, it.index, 0, it.offset, it.size)
                    }
                }
            },
            viewportHeight = {
                state.layoutInfo.viewportEndOffset - state.layoutInfo.viewportStartOffset
            },
            totalCount = { state.layoutInfo.totalItemsCount },
            reveal = { state.scrollToItem(it) },
            scrollBy = { state.scrollBy(it) }
        )
    }.also {
        it.columns = 1
        it.horizontal = horizontal
        it.isItem = { index -> currentIsItem(index) }
        it.exitAtEdges = LocalFocusRing.current
        RestoreFocusOnChange(it) { state.layoutInfo.totalItemsCount }
    }
}

@Composable
private fun RestoreFocusOnChange(keyboard: KeyboardCollectionState, count: () -> Int) {
    LaunchedEffect(keyboard) { keyboard.claimHandoff() }

    LaunchedEffect(keyboard) {
        snapshotFlow(count).drop(1).collect { keyboard.onCountChanged() }
    }
}
