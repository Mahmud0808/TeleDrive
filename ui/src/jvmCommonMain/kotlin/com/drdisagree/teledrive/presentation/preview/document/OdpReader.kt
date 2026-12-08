package com.drdisagree.teledrive.presentation.preview.document

import java.io.File

internal object OdpReader {

    fun read(file: File): DocumentContent = ZipPackage(file).use { pkg ->
        val content = pkg.xml("content.xml") ?: error("Missing content.xml")
        val stylesRoot = runCatching { pkg.xml("styles.xml") }.getOrNull()
        val styles = OdfStyles(listOfNotNull(stylesRoot, content))
        val presentation = content.child("body")?.child("presentation")
            ?: error("Missing presentation body")
        val out = BlockCollector()
        val text = OdfText(pkg, styles, out)
        presentation.children("page").forEachIndexed { index, page ->
            if (out.isFull) {
                out.markTruncated()
                return@forEachIndexed
            }
            out.add(DocBlock.SlideHeader(index + 1))
            runCatching { text.shapes(page) }
        }
        out.build()
    }
}
