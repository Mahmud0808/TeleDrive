package com.drdisagree.teledrive.presentation.preview.document

import java.io.File

internal object OdtReader {

    fun read(file: File): DocumentContent = ZipPackage(file).use { pkg ->
        val content = pkg.xml("content.xml") ?: error("Missing content.xml")
        val stylesRoot = runCatching { pkg.xml("styles.xml") }.getOrNull()
        val styles = OdfStyles(listOfNotNull(stylesRoot, content))
        val body = content.child("body")?.child("text") ?: error("Missing text body")
        val out = BlockCollector()
        OdfText(pkg, styles, out).blocks(body)
        out.build()
    }
}
