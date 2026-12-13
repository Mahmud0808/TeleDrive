package com.drdisagree.teledrive.desktop.ui.pdf

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import com.drdisagree.teledrive.desktop.ui.DesktopPdfDocument
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PdfPages(document: DesktopPdfDocument) {
    val listState = rememberLazyListState()
    val horizontal = rememberScrollState()
    var zoom by remember(document) { mutableFloatStateOf(1f) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPointerEvent(PointerEventType.Scroll, PointerEventPass.Initial) { event ->
                if (event.keyboardModifiers.isCtrlPressed) {
                    val delta = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                    if (delta != 0f) {
                        zoom = (zoom * if (delta < 0) ZOOM_STEP else 1 / ZOOM_STEP).coerceIn(MIN_ZOOM, MAX_ZOOM)
                    }
                    event.changes.forEach { it.consume() }
                }
            }
    ) {
        val pageWidth = min((maxWidth - PAGE_MARGIN * 2).coerceAtLeast(MIN_PAGE_WIDTH), MAX_PAGE_WIDTH) * zoom
        val columnWidth = max(maxWidth, pageWidth + PAGE_MARGIN * 2)
        Box(modifier = Modifier.fillMaxSize().horizontalScroll(horizontal)) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(columnWidth).fillMaxHeight()
            ) {
                items(document.pageSizes.size) { index ->
                    PdfPage(document = document, index = index, width = pageWidth)
                }
            }
        }
        VerticalScrollbar(listState)
        if (horizontal.maxValue > 0) {
            HorizontalScrollbar(horizontal, Modifier.align(Alignment.BottomCenter))
        }
        PageIndicator(listState, document.pageSizes.size, Modifier.align(Alignment.BottomCenter))
    }
}

private val PAGE_MARGIN = 24.dp
private val MAX_PAGE_WIDTH = 900.dp
private val MIN_PAGE_WIDTH = 120.dp
private const val ZOOM_STEP = 1.1f
private const val MIN_ZOOM = 0.5f
private const val MAX_ZOOM = 4f
