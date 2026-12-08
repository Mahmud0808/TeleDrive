package com.drdisagree.teledrive.presentation.preview.document

import java.io.File

internal object EpubReader {

    private data class Item(val path: String, val mediaType: String)

    fun read(file: File): DocumentContent = ZipPackage(file).use { pkg ->
        val opfPath = runCatching { pkg.xml("META-INF/container.xml") }.getOrNull()
            ?.descendants("rootfile")
            ?.firstNotNullOfOrNull { it.attr("full-path") }
            ?: pkg.names.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
            ?: error("Missing package document")
        val opf = pkg.xml(opfPath) ?: error("Missing package document")
        val baseDir = ZipPackage.normalize(opfPath).substringBeforeLast('/', "")

        val manifest = opf.child("manifest")?.children("item").orEmpty().mapNotNull { item ->
            val id = item.attr("id") ?: return@mapNotNull null
            val href = item.attr("href") ?: return@mapNotNull null
            id to Item(ZipPackage.resolve(baseDir, href), item.attr("media-type").orEmpty())
        }.toMap()

        val spine = opf.child("spine")?.children("itemref").orEmpty()
            .mapNotNull { it.attr("idref")?.let(manifest::get) }
            .ifEmpty { manifest.values.toList() }
            .filter(::isDocument)

        val out = BlockCollector()
        opf.child("metadata")?.descendants("title")?.firstOrNull()?.textContent?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { out.add(DocBlock.Heading(1, listOf(TextRun(it)))) }

        spine.forEachIndexed { index, item ->
            if (out.isFull) {
                out.markTruncated()
                return@forEachIndexed
            }
            val bytes = runCatching { pkg.bytes(item.path) }.getOrNull() ?: return@forEachIndexed
            if (index > 0) out.add(DocBlock.Divider)
            runCatching { HtmlBlocks.append(bytes, item.path, pkg, out) }
        }
        out.build()
    }

    private fun isDocument(item: Item): Boolean {
        val type = item.mediaType.lowercase()
        if (type == "application/xhtml+xml" || type == "text/html") return true
        val extension = item.path.substringAfterLast('.', "").lowercase()
        return type.isEmpty() && extension in setOf("xhtml", "html", "htm")
    }
}
