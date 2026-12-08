package com.drdisagree.teledrive.desktop.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import java.io.Closeable
import java.io.File
import java.util.concurrent.Executors

class DesktopPdfDocument private constructor(private val document: PDDocument) : Closeable {

    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "pdf-render").apply { isDaemon = true }
    }
    private val dispatcher = executor.asCoroutineDispatcher()
    private val renderer = PDFRenderer(document).apply { isSubsamplingAllowed = true }
    private val cache = object : LinkedHashMap<Pair<Int, Int>, ImageBitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<Int, Int>, ImageBitmap>?): Boolean =
            size > CACHED_PAGES
    }

    val pageSizes: List<Size> = (0 until document.numberOfPages).map { index ->
        val page = document.getPage(index)
        val box = page.cropBox
        if (page.rotation % 180 != 0) Size(box.height, box.width) else Size(box.width, box.height)
    }

    suspend fun render(index: Int, widthPx: Int): ImageBitmap = withContext(dispatcher) {
        val width = widthPx.coerceIn(1, MAX_RENDER_WIDTH)
        cache[index to width] ?: run {
            val scale = width / pageSizes[index].width
            renderer.renderImage(index, scale, ImageType.RGB).toComposeImageBitmap()
                .also { cache[index to width] = it }
        }
    }

    override fun close() {
        executor.execute {
            cache.clear()
            document.close()
        }
        executor.shutdown()
    }

    companion object {
        private const val CACHED_PAGES = 12
        private const val MAX_RENDER_WIDTH = 4096

        suspend fun open(file: File): DesktopPdfDocument = withContext(Dispatchers.IO) {
            DesktopPdfDocument(Loader.loadPDF(file))
        }
    }
}
