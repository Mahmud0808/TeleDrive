package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.util.zip.ZipFile

internal class ZipPackage(file: File) : Closeable {

    private val zip = ZipFile(file)

    private val entries = zip.entries().asSequence()
        .filterNot { it.isDirectory }
        .associateBy { it.name.trimStart('/') }

    val names: Set<String>
        get() = entries.keys

    fun exists(path: String): Boolean = normalize(path) in entries

    fun bytes(path: String, limit: Long = DocumentLimits.MAX_PART_BYTES): ByteArray? {
        val entry = entries[normalize(path)] ?: return null
        if (entry.size > limit) return null
        zip.getInputStream(entry).use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > limit) return null
                output.write(buffer, 0, count)
            }
            return output.toByteArray()
        }
    }

    fun xml(path: String): Element? = bytes(path)?.let(XmlDom::parse)

    fun image(path: String): ByteArray? {
        val extension = path.substringAfterLast('.', "").lowercase()
        if (extension !in IMAGE_EXTENSIONS) return null
        return bytes(path, DocumentLimits.MAX_IMAGE_BYTES)
    }

    fun relationships(part: String): Map<String, Relationship> {
        val normalized = normalize(part)
        val dir = normalized.substringBeforeLast('/', "")
        val name = normalized.substringAfterLast('/')
        val relsPath = if (dir.isEmpty()) "_rels/$name.rels" else "$dir/_rels/$name.rels"
        val root = runCatching { xml(relsPath) }.getOrNull() ?: return emptyMap()
        return root.children("Relationship").mapNotNull { rel ->
            val id = rel.attr("Id") ?: return@mapNotNull null
            val target = rel.attr("Target") ?: return@mapNotNull null
            val external = rel.attr("TargetMode") == "External"
            id to Relationship(
                target = if (external) target else resolve(dir, target),
                type = rel.attr("Type").orEmpty().substringAfterLast('/'),
                external = external
            )
        }.toMap()
    }

    override fun close() {
        zip.close()
    }

    data class Relationship(val target: String, val type: String, val external: Boolean)

    companion object {
        private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "bmp", "webp")

        fun normalize(path: String): String = path.replace('\\', '/').trimStart('/')

        fun resolve(baseDir: String, target: String): String {
            val decoded = runCatching { java.net.URLDecoder.decode(target, "UTF-8") }.getOrDefault(target)
            val clean = decoded.substringBefore('#')
            val start = if (clean.startsWith("/")) emptyList() else baseDir.split('/').filter { it.isNotEmpty() }
            val segments = ArrayDeque(start)
            clean.split('/').forEach { segment ->
                when (segment) {
                    "", "." -> Unit
                    ".." -> segments.removeLastOrNull()
                    else -> segments.addLast(segment)
                }
            }
            return segments.joinToString("/")
        }
    }
}
