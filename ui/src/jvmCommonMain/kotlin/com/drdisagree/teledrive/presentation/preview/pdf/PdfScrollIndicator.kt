package com.drdisagree.teledrive.presentation.preview.pdf

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import io.github.yuroyami.kitepdf.PdfDocument
import io.github.yuroyami.kitepdf.compose.KiteDocViewState
import io.github.yuroyami.kitepdf.compose.KitePageIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

@Composable
internal fun BoxScope.PdfScrollIndicator(
    state: KiteDocViewState,
    document: PdfDocument?,
    contentPadding: PaddingValues,
    showPageNumber: Boolean
) {
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collectLatest { scrolling ->
            if (scrolling) {
                shown = true
            } else {
                delay(HIDE_DELAY_MS)
                shown = false
            }
        }
    }

    val aspects by produceState<FloatArray?>(null, document) {
        if (document == null) return@produceState
        value = withContext(Dispatchers.Default) {
            val pages = document.pages
            FloatArray(pages.size) { index ->
                val page = pages[index]
                if (page.displayWidth > 0.0) (page.displayHeight / page.displayWidth).toFloat() else 1f
            }
        }
    }

    val heights = aspects

    val thumbColor = MaterialTheme.colorScheme.primary

    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.matchParentSize()
    ) {
        Box(Modifier.fillMaxSize()) {
            if (heights != null && heights.size > 1) Box(
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val spacing = PAGE_SPACING.toPx()
                        val top = contentPadding.calculateTopPadding().toPx()
                        val bottom = contentPadding.calculateBottomPadding().toPx()
                        val maxPage = (size.height - top - bottom).coerceAtLeast(1f)

                        val starts = FloatArray(heights.size)
                        var total = top
                        heights.forEachIndexed { index, aspect ->
                            starts[index] = total
                            total += minOf(size.width * aspect, maxPage) +
                                if (index < heights.lastIndex) spacing else 0f
                        }
                        total += bottom

                        val track = size.height - top - bottom - 2 * TRACK_INSET.toPx()
                        val thumbLength = (track * size.height / total)
                            .coerceIn(MIN_THUMB.toPx(), track)
                        val width = THUMB_WIDTH.toPx()
                        val x = size.width - width - TRACK_INSET.toPx()

                        onDrawBehind {
                            if (track <= 0f || total <= size.height) return@onDrawBehind

                            val position = state.currentScrollPosition
                            val leading = position.location.page.coerceIn(0, heights.lastIndex)
                            val scrolled = starts[leading] - top + position.offsetPx
                            val fraction = (scrolled / (total - size.height)).coerceIn(0f, 1f)
                            val y = top + TRACK_INSET.toPx() + (track - thumbLength) * fraction

                            drawRoundRect(
                                color = thumbColor,
                                topLeft = Offset(x, y),
                                size = Size(width, thumbLength),
                                cornerRadius = CornerRadius(width / 2)
                            )
                        }
                    }
            )

            if (showPageNumber) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(contentPadding)
                        .padding(start = 16.dp, bottom = 20.dp)
                ) {
                    KitePageIndicator(
                        state = state,
                        textStyle = MaterialTheme.typography.labelLarge
                            .copy(color = MaterialTheme.colorScheme.inverseOnSurface),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

private const val HIDE_DELAY_MS = 1_000L
private val PAGE_SPACING = 8.dp
private val THUMB_WIDTH = 4.dp
private val TRACK_INSET = 4.dp
private val MIN_THUMB = 32.dp
