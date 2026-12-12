package com.drdisagree.teledrive.desktop.ui.pdf

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.drdisagree.teledrive.desktop.ui.DesktopPdfDocument

@Composable
internal fun PdfPage(document: DesktopPdfDocument, index: Int, width: Dp) {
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

private const val RERENDER_DELAY_MS = 150L
