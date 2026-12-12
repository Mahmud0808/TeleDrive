package com.drdisagree.teledrive.presentation.preview

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.components.ErrorState
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_pdf_open_failed
import java.io.File
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import org.jetbrains.compose.resources.stringResource
import com.drdisagree.teledrive.presentation.preview.pdf.PdfPage

/**
 * Rendering is serialized because PdfRenderer is not thread-safe; bitmaps are kept only while
 * visible.
 */
@Composable
fun PdfPreview(path: String, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val scale = remember(path) { Animatable(1f) }
    val offset = remember(path) { Animatable(Offset.Zero, Offset.VectorConverter) }
    var viewport by remember(path) { mutableStateOf(IntSize.Zero) }
    val rendererState = remember(path) { mutableStateOf<PdfRenderer?>(null) }
    val renderMutex = remember(path) { Mutex() }
    val error = remember(path) { mutableStateOf<String?>(null) }

    val openFailedMessage = stringResource(Res.string.preview_pdf_open_failed)
    DisposableEffect(path) {
        try {
            val descriptor = ParcelFileDescriptor.open(
                File(path),
                ParcelFileDescriptor.MODE_READ_ONLY
            )
            rendererState.value = PdfRenderer(descriptor)
        } catch (_: Exception) {
            error.value = openFailedMessage
        }
        onDispose {
            runCatching { rendererState.value?.close() }
            rendererState.value = null
        }
    }

    error.value?.let {
        ErrorState(message = it, modifier = modifier)
        return
    }
    val renderer = rendererState.value ?: run {
        LoadingState(modifier = modifier)
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewport = it }
            .pointerInput(path) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        val zoomedIn = scale.value > 1f
                        val target = if (zoomedIn) 1f else DOUBLE_TAP_SCALE
                        val focus = if (zoomedIn) {
                            Offset.Zero
                        } else {
                            clampPdfOffset(
                                Offset(
                                    (viewport.width / 2f - tapOffset.x) * (target - 1f),
                                    (viewport.height / 2f - tapOffset.y) * (target - 1f)
                                ),
                                target,
                                viewport
                            )
                        }
                        scope.launch {
                            launch { scale.animateTo(target, tween(ZOOM_ANIMATION_MS)) }
                            launch { offset.animateTo(focus, tween(ZOOM_ANIMATION_MS)) }
                        }
                    }
                )
            }
            .pointerInput(path) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.isConsumed }) break
                        val pinching = event.changes.count { it.pressed } > 1
                        if (pinching || scale.value > 1f) {
                            val target = (scale.value * event.calculateZoom()).coerceIn(1f, MAX_SCALE)
                            val moved = if (target > 1f) {
                                clampPdfOffset(offset.value + event.calculatePan(), target, viewport)
                            } else {
                                Offset.Zero
                            }
                            scope.launch {
                                launch { scale.snapTo(target) }
                                launch { offset.snapTo(moved) }
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    translationX = offset.value.x
                    translationY = offset.value.y
                },
            contentPadding = WindowInsets.systemBars
                .asPaddingValues()
                .add(top = PreviewTopBarHeight + 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(count = renderer.pageCount, key = { it }) { pageIndex ->
                PdfPage(
                    renderer = renderer,
                    renderMutex = renderMutex,
                    pageIndex = pageIndex,
                    onJumpToPage = { target ->
                        scope.launch { listState.animateScrollToItem(target) }
                    }
                )
            }
        }
    }
}

private fun clampPdfOffset(target: Offset, scale: Float, viewport: IntSize): Offset {
    val maxX = viewport.width * (scale - 1f) / 2f
    val maxY = viewport.height * (scale - 1f) / 2f
    return Offset(
        x = target.x.coerceIn(-maxX, maxX),
        y = target.y.coerceIn(-maxY, maxY)
    )
}

private const val MAX_SCALE = 6f
private const val DOUBLE_TAP_SCALE = 2.5f
private const val ZOOM_ANIMATION_MS = 250
