package com.drdisagree.teledrive.presentation.preview.pdf

import com.drdisagree.teledrive.presentation.preview.document.DocumentFormat
import io.github.yuroyami.kitepdf.PdfDocument
import io.github.yuroyami.kitepdf.core.KiteDocument
import io.github.yuroyami.kitepdf.core.KiteFileSource
import io.github.yuroyami.kitepdf.epub.EpubDocument
import io.github.yuroyami.kitepdf.epub.EpubSettings
import java.io.File

internal class OpenedPdf private constructor(
    private val source: AutoCloseable?,
    val document: KiteDocument
) : AutoCloseable {

    override fun close() {
        runCatching { document.close() }
        runCatching { source?.close() }
    }

    companion object {
        fun open(file: File): OpenedPdf {
            if (DocumentFormat.of(file.name) == DocumentFormat.EPUB) {
                return OpenedPdf(null, EpubDocument.open(file.readBytes(), EpubSettings()))
            }

            val source = KiteFileSource(file)
            return try {
                OpenedPdf(source, PdfDocument.open(source, null))
            } catch (e: Throwable) {
                source.close()
                throw e
            }
        }
    }
}
