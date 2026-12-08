package com.drdisagree.teledrive.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun DesktopPdfPreview(path: String, fallback: @Composable () -> Unit) {
    val result by produceState<Result<DesktopPdfDocument>?>(null, path) {
        val opened = runCatching { DesktopPdfDocument.open(File(path)) }
        value = opened
        awaitDispose { opened.getOrNull()?.close() }
    }
    val current = result
    when {
        current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        current.isFailure -> fallback()
        else -> PdfPages(current.getOrThrow())
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PdfPages(document: DesktopPdfDocument) {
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

@Composable
private fun PdfPage(document: DesktopPdfDocument, index: Int, width: Dp) {
    val size = document.pageSizes[index]
    val widthPx = with(LocalDensity.current) { width.roundToPx() }
    var bitmap by remember(document, index) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(document, index, widthPx) {
        if (bitmap != null) delay(RERENDER_DELAY_MS)
        bitmap = runCatching { document.render(index, widthPx) }.getOrNull() ?: bitmap
    }
    Box(
        modifier = Modifier
            .padding(vertical = 6.dp)
            .width(width)
            .aspectRatio(size.width / size.height)
            .background(Color.White)
    ) {
        bitmap?.let { image ->
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun PageIndicator(listState: LazyListState, pages: Int, modifier: Modifier) {
    if (pages < 2) return
    val current by remember(listState) {
        derivedStateOf {
            val visible = listState.layoutInfo.visibleItemsInfo
            val viewportCenter = (listState.layoutInfo.viewportStartOffset + listState.layoutInfo.viewportEndOffset) / 2
            (visible.firstOrNull { it.offset + it.size > viewportCenter }?.index ?: listState.firstVisibleItemIndex) + 1
        }
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.85f),
        modifier = modifier.padding(bottom = 20.dp)
    ) {
        Text(
            text = "$current / $pages",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

private val PAGE_MARGIN = 24.dp
private val MAX_PAGE_WIDTH = 900.dp
private val MIN_PAGE_WIDTH = 120.dp
private const val ZOOM_STEP = 1.1f
private const val MIN_ZOOM = 0.5f
private const val MAX_ZOOM = 4f
private const val RERENDER_DELAY_MS = 150L
