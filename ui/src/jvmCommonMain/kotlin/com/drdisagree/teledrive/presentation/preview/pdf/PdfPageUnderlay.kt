package com.drdisagree.teledrive.presentation.preview.pdf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import io.github.yuroyami.kitepdf.PdfDocument
import io.github.yuroyami.kitepdf.compose.KiteDocViewState
import io.github.yuroyami.kitepdf.core.KiteRectangle

@Composable
internal fun PdfPageUnderlay(
    state: KiteDocViewState,
    document: PdfDocument,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.fillMaxSize().clipToBounds()) {
        for (index in state.visiblePages) {
            val page = document.pages.getOrNull(index) ?: continue
            val bounds = KiteRectangle(0.0, 0.0, page.displayWidth, page.displayHeight)
            val rect = state.displayRectToViewport(index, bounds) ?: continue
            drawRect(color, rect.topLeft, rect.size)
        }
    }
}
