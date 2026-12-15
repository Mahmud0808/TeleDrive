package com.drdisagree.teledrive.presentation.preview.pdf

import io.github.yuroyami.kitepdf.PdfDocument
import io.github.yuroyami.kitepdf.core.KiteFileSource
import java.io.File

internal class OpenedPdf private constructor(
    private val source: KiteFileSource,
    val document: PdfDocument
) : AutoCloseable {

    override fun close() {
        runCatching { document.close() }
        runCatching { source.close() }
    }

    companion object {
        fun open(file: File): OpenedPdf {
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
