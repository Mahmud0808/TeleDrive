package com.drdisagree.teledrive.core.media

import org.w3c.dom.Element
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLDecoder
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

object EmbeddedPreview {

    private const val MAX_IMAGE_BYTES = 16L * 1024 * 1024
    private const val MAX_XML_BYTES = 2L * 1024 * 1024

    private val PACKAGE_THUMBNAILS = listOf(
        "docProps/thumbnail.jpeg",
        "docProps/thumbnail.jpg",
        "docProps/thumbnail.png",
        "Thumbnails/thumbnail.png"
    )

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")

    fun extract(file: File, fileName: String): ByteArray? {
        if (!file.isFile || !ThumbnailSupport.hasEmbeddedPreview(fileName)) return null

        return runCatching {
            ZipFile(file).use { zip ->
                if (fileName.substringAfterLast('.').equals("epub", ignoreCase = true)) {
                    epubCover(zip)
                } else {
                    PACKAGE_THUMBNAILS.firstNotNullOfOrNull { readEntry(zip, it, MAX_IMAGE_BYTES) }
                }
            }
        }.getOrNull()
    }

    private fun epubCover(zip: ZipFile): ByteArray? {
        val container = readEntry(zip, "META-INF/container.xml", MAX_XML_BYTES)?.let(::parse)
            ?: return null
        val opfPath = container.elements("rootfile")
            .firstNotNullOfOrNull { it.getAttribute("full-path").takeIf(String::isNotBlank) }
            ?: return null
        val opf = readEntry(zip, opfPath, MAX_XML_BYTES)?.let(::parse) ?: return null

        val items = opf.elements("item")
        val coverId = opf.elements("meta")
            .firstOrNull { it.getAttribute("name") == "cover" }
            ?.getAttribute("content")
        val cover = items.firstOrNull { "cover-image" in it.getAttribute("properties").split(' ') }
            ?: items.firstOrNull { coverId != null && it.getAttribute("id") == coverId }
            ?: items.firstOrNull {
                it.getAttribute("media-type").startsWith("image/") &&
                        (it.getAttribute("id").contains("cover", ignoreCase = true) ||
                                it.getAttribute("href").contains("cover", ignoreCase = true))
            }
            ?: return null

        val href = URLDecoder.decode(cover.getAttribute("href"), "UTF-8")
        if (href.substringAfterLast('.').lowercase() !in IMAGE_EXTENSIONS &&
            !cover.getAttribute("media-type").startsWith("image/")
        ) return null

        return readEntry(zip, resolve(opfPath, href), MAX_IMAGE_BYTES)
    }

    private fun resolve(basePath: String, href: String): String {
        val parts = basePath.substringBeforeLast('/', "").split('/').filter(String::isNotEmpty)
            .toMutableList()

        for (segment in href.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> parts.removeLastOrNull()
                else -> parts += segment
            }
        }

        return parts.joinToString("/")
    }

    private fun readEntry(zip: ZipFile, name: String, limit: Long): ByteArray? {
        val entry = zip.getEntry(name) ?: return null
        if (entry.isDirectory || entry.size > limit) return null

        return zip.getInputStream(entry).use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)

            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                output.write(buffer, 0, read)
                if (output.size() > limit) return null
            }

            output.toByteArray().takeIf { it.isNotEmpty() }
        }
    }

    private fun parse(bytes: ByteArray): Element? = runCatching {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isExpandEntityReferences = false
            for (feature in DISABLED_FEATURES) runCatching { setFeature(feature, false) }
        }

        factory.newDocumentBuilder().parse(bytes.inputStream()).documentElement
    }.getOrNull()

    private fun Element.elements(localName: String): List<Element> {
        val nodes = getElementsByTagNameNS("*", localName)
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    }

    private val DISABLED_FEATURES = listOf(
        "http://xml.org/sax/features/external-general-entities",
        "http://xml.org/sax/features/external-parameter-entities",
        "http://apache.org/xml/features/nonvalidating/load-external-dtd"
    )
}
