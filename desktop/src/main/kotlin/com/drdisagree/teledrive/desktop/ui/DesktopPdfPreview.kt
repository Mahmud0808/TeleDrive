package com.drdisagree.teledrive.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.desktop.ui.pdf.PdfPages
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
