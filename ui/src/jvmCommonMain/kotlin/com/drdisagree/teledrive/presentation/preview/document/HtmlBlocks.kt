package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element
import java.nio.charset.Charset
import java.util.Base64

internal object HtmlBlocks {

    fun append(bytes: ByteArray, path: String, pkg: ZipPackage?, out: BlockCollector) {
        val prepared = prepare(bytes)
        val root = runCatching { XmlDom.parse(prepared) }.getOrNull()
        if (root == null) {
            fallback(String(prepared, Charsets.UTF_8), out)
            return
        }
        val body = if (root.tag.equals("body", ignoreCase = true)) root else root.descendants("body").firstOrNull() ?: root
        Walker(pkg, path.substringBeforeLast('/', ""), out).run(body)
    }

    fun prepare(bytes: ByteArray): ByteArray {
        val text = decode(bytes)
            .replace(XML_DECLARATION_ENCODING, "$1")
            .replace(NAMED_ENTITY) { match ->
                val name = match.groupValues[1]
                when {
                    name in XML_ENTITIES -> match.value
                    else -> ENTITIES[name]?.let { "&#$it;" } ?: ""
                }
            }
            .replace(BARE_AMPERSAND, "&amp;")
        return text.toByteArray(Charsets.UTF_8)
    }

    private fun decode(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            val first = bytes[0].toInt() and 0xFF
            val second = bytes[1].toInt() and 0xFF
            if (first == 0xFE && second == 0xFF) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            if (first == 0xFF && second == 0xFE) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xEF &&
            (bytes[1].toInt() and 0xFF) == 0xBB &&
            (bytes[2].toInt() and 0xFF) == 0xBF
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        val head = String(bytes, 0, minOf(bytes.size, 256), Charsets.ISO_8859_1)
        val declared = DECLARED_ENCODING.find(head)?.groupValues?.get(1)
        val charset = declared?.let { runCatching { Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8
        return String(bytes, charset)
    }

    private fun fallback(html: String, out: BlockCollector) {
        val text = html
            .replace(INVISIBLE_BLOCKS, " ")
            .replace(BLOCK_TAGS, "\n")
            .replace(ANY_TAG, "")
        text.split('\n').forEach { line ->
            val clean = decodeEntities(line).replace(WHITESPACE, " ").trim()
            if (clean.isNotEmpty()) out.add(DocBlock.Paragraph(listOf(TextRun(clean))))
        }
    }

    private fun decodeEntities(text: String): String = text.replace(ANY_ENTITY) { match ->
        val body = match.groupValues[1]
        val code = when {
            body.startsWith("#x") || body.startsWith("#X") -> body.substring(2).toIntOrNull(16)
            body.startsWith("#") -> body.substring(1).toIntOrNull()
            else -> when (body) {
                "amp" -> '&'.code
                "lt" -> '<'.code
                "gt" -> '>'.code
                "quot" -> '"'.code
                "apos" -> '\''.code
                else -> ENTITIES[body]
            }
        }
        code?.takeIf { Character.isValidCodePoint(it) }?.let { String(Character.toChars(it)) } ?: ""
    }

    private data class Format(
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strike: Boolean = false,
        val monospace: Boolean = false,
        val url: String? = null
    )

    private class Walker(
        private val pkg: ZipPackage?,
        private val baseDir: String,
        private val out: BlockCollector
    ) {
        private val runs = mutableListOf<TextRun>()
        private var pendingMarker: String? = null
        private var indent = 0
        private var listDepth = 0
        private var quote = false
        private var pre = false
        private var inlineOnly = false

        fun run(body: Element) {
            walk(body, Format())
            flush()
        }

        private fun walk(node: Element, format: Format) {
            val nodes = node.childNodes
            for (index in 0 until nodes.length) {
                if (out.isFull) {
                    out.markTruncated()
                    return
                }
                val child = nodes.item(index)
                if (child.isText()) {
                    appendText(child.nodeValue.orEmpty(), format)
                    continue
                }
                val element = child as? Element ?: continue
                runCatching { handle(element, format) }
            }
        }

        private fun handle(element: Element, format: Format) {
            val tag = element.tag.lowercase()
            if (tag in SKIPPED) return
            inlineFormat(tag, element, format)?.let {
                walk(element, it)
                return
            }
            if (inlineOnly) {
                when (tag) {
                    "br" -> appendRaw("\n", format)
                    "img", "image", "hr" -> Unit
                    else -> {
                        val block = tag in BLOCK_TAGS_SET
                        if (block) newline(format)
                        walk(element, if (tag.isHeading() || tag == "th") format.copy(bold = true) else format)
                        if (block) newline(format)
                    }
                }
                return
            }
            when {
                tag.isHeading() -> {
                    flush()
                    out.add(DocBlock.Heading(tag[1].digitToInt(), inlineRuns(element, format)))
                }

                tag == "ul" || tag == "ol" -> {
                    flush()
                    list(element, format, tag == "ol")
                    flush()
                }

                tag == "li" -> {
                    flush()
                    pendingMarker = "•"
                    walk(element, format)
                    flush()
                    pendingMarker = null
                }

                tag == "blockquote" -> {
                    flush()
                    val saved = quote
                    quote = true
                    walk(element, format)
                    flush()
                    quote = saved
                }

                tag == "pre" -> {
                    flush()
                    val saved = pre
                    pre = true
                    walk(element, format.copy(monospace = true))
                    flush()
                    pre = saved
                }

                tag == "table" -> {
                    flush()
                    table(element, format)
                }

                tag == "hr" -> {
                    flush()
                    out.add(DocBlock.Divider)
                }

                tag == "br" -> appendRaw("\n", format)
                tag == "img" || tag == "image" -> {
                    flush()
                    image(element)
                }

                tag in BLOCK_TAGS_SET -> {
                    flush()
                    walk(element, format)
                    flush()
                }

                else -> walk(element, format)
            }
        }

        private fun inlineFormat(tag: String, element: Element, format: Format): Format? = when (tag) {
            "b", "strong" -> format.copy(bold = true)
            "i", "em", "cite", "var", "dfn" -> format.copy(italic = true)
            "u", "ins" -> format.copy(underline = true)
            "s", "del", "strike" -> format.copy(strike = true)
            "code", "tt", "kbd", "samp" -> format.copy(monospace = true)
            "a" -> format.copy(url = safeUrl(element.attr("href")) ?: format.url)
            "span", "small", "big", "font", "abbr", "q", "mark", "label", "time", "sup", "sub", "bdi", "bdo", "ruby", "rb" -> format
            else -> null
        }

        private fun list(element: Element, format: Format, ordered: Boolean) {
            var counter = element.attr("start")?.toIntOrNull()?.minus(1) ?: 0
            val savedIndent = indent
            listDepth++
            for (item in element.children()) {
                if (out.isFull) break
                if (item.tag.lowercase() == "li") {
                    counter = item.attr("value")?.toIntOrNull() ?: (counter + 1)
                    pendingMarker = if (ordered) "$counter." else "•"
                    indent = listDepth - 1
                    walk(item, format)
                    flush()
                    pendingMarker = null
                    indent = savedIndent
                } else {
                    handle(item, format)
                }
            }
            listDepth--
            indent = savedIndent
        }

        private fun table(element: Element, format: Format) {
            val rows = mutableListOf<List<List<TextRun>>>()
            var truncated = false

            fun row(row: Element) {
                val cells = mutableListOf<List<TextRun>>()
                for (cell in row.children()) {
                    val tag = cell.tag.lowercase()
                    if (tag != "td" && tag != "th") continue
                    val content = inlineRuns(cell, if (tag == "th") format.copy(bold = true) else format)
                    val span = (cell.attr("colspan")?.toIntOrNull() ?: 1).coerceIn(1, DocumentLimits.MAX_COLUMNS)
                    if (cells.size >= DocumentLimits.MAX_COLUMNS) {
                        truncated = true
                        break
                    }
                    cells += content
                    repeat(minOf(span - 1, DocumentLimits.MAX_COLUMNS - cells.size)) { cells += emptyList<TextRun>() }
                }
                if (rows.size < DocumentLimits.MAX_ROWS) rows += cells else truncated = true
            }

            fun walkRows(container: Element) {
                container.children().forEach { child ->
                    when (child.tag.lowercase()) {
                        "tr" -> row(child)
                        "thead", "tbody", "tfoot" -> walkRows(child)
                        "caption" -> {
                            val caption = inlineRuns(child, format.copy(bold = true))
                            if (caption.isNotEmpty()) out.add(DocBlock.Paragraph(caption))
                        }
                    }
                }
            }

            walkRows(element)
            if (truncated) out.markTruncated()
            if (rows.any { it.isNotEmpty() }) out.add(DocBlock.Table(rows))
        }

        private fun image(element: Element) {
            val source = element.attr("src") ?: element.attr("href") ?: return
            val bytes = if (source.startsWith("data:", ignoreCase = true)) {
                dataUri(source)
            } else {
                pkg?.image(ZipPackage.resolve(baseDir, source))
            }
            if (bytes != null) out.add(DocBlock.Image(bytes))
        }

        private fun dataUri(source: String): ByteArray? {
            val header = source.substringBefore(',')
            if (!header.contains(";base64", ignoreCase = true)) return null
            if (!header.substringAfter(':').startsWith("image/", ignoreCase = true)) return null
            val data = source.substringAfter(',')
            if (data.length > DocumentLimits.MAX_IMAGE_BYTES * 4 / 3) return null
            return runCatching { Base64.getMimeDecoder().decode(data) }.getOrNull()
        }

        private fun inlineRuns(element: Element, format: Format): List<TextRun> {
            val saved = runs.toList()
            val savedInline = inlineOnly
            runs.clear()
            inlineOnly = true
            walk(element, format)
            val result = tidy(runs.toList())
            runs.clear()
            runs.addAll(saved)
            inlineOnly = savedInline
            return result
        }

        private fun appendText(text: String, format: Format) {
            if (pre) {
                appendRaw(text.replace("\r\n", "\n").replace('\r', '\n'), format)
                return
            }
            var value = text.replace(WHITESPACE, " ")
            val last = runs.lastOrNull()?.text?.lastOrNull()
            if (last == null || last == ' ' || last == '\n') value = value.trimStart(' ')
            if (value.isNotEmpty()) appendRaw(value, format)
        }

        private fun appendRaw(text: String, format: Format) {
            if (text.isEmpty()) return
            runs += TextRun(
                text = text,
                bold = format.bold,
                italic = format.italic,
                underline = format.underline,
                strike = format.strike,
                monospace = format.monospace,
                url = format.url
            )
        }

        private fun newline(format: Format) {
            val last = runs.lastOrNull()?.text?.lastOrNull() ?: return
            if (last != '\n') appendRaw("\n", format)
        }

        private fun flush() {
            val result = if (pre) tidyPre(runs.toList()) else tidy(runs.toList())
            runs.clear()
            if (result.none { it.text.isNotBlank() }) return
            out.add(
                DocBlock.Paragraph(
                    runs = result,
                    listMarker = pendingMarker,
                    indent = indent,
                    quote = quote,
                    preformatted = pre
                )
            )
            pendingMarker = null
        }

        private fun tidyPre(items: List<TextRun>): List<TextRun> {
            val merged = merge(items).toMutableList()
            if (merged.isNotEmpty() && merged.first().text.startsWith("\n")) {
                merged[0] = merged.first().let { it.copy(text = it.text.removePrefix("\n")) }
            }
            if (merged.isNotEmpty()) {
                merged[merged.lastIndex] = merged.last().let { it.copy(text = it.text.trimEnd()) }
            }
            return merged.filter { it.text.isNotEmpty() }
        }

        private fun tidy(items: List<TextRun>): List<TextRun> {
            val merged = merge(items).toMutableList()
            if (merged.isNotEmpty()) {
                merged[0] = merged.first().let { it.copy(text = it.text.trimStart()) }
                merged[merged.lastIndex] = merged.last().let { it.copy(text = it.text.trimEnd()) }
            }
            return merged.filter { it.text.isNotEmpty() }
        }

        private fun merge(items: List<TextRun>): List<TextRun> {
            val merged = mutableListOf<TextRun>()
            items.forEach { run ->
                val last = merged.lastOrNull()
                if (last != null && last.copy(text = "") == run.copy(text = "")) {
                    merged[merged.lastIndex] = last.copy(text = last.text + run.text)
                } else {
                    merged += run
                }
            }
            return merged
        }

        private fun String.isHeading(): Boolean = length == 2 && this[0] == 'h' && this[1] in '1'..'6'

        private fun safeUrl(href: String?): String? {
            val trimmed = href?.trim() ?: return null
            val lower = trimmed.lowercase()
            return trimmed.takeIf {
                lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("mailto:")
            }
        }
    }

    private val WHITESPACE = Regex("\\s+")
    private val NAMED_ENTITY = Regex("&([A-Za-z][A-Za-z0-9]*);")
    private val ANY_ENTITY = Regex("&(#[xX][0-9a-fA-F]+|#[0-9]+|[A-Za-z][A-Za-z0-9]*);")
    private val BARE_AMPERSAND = Regex("&(?!#?[A-Za-z0-9]+;)")
    private val XML_DECLARATION_ENCODING = Regex("(<\\?xml[^>]*?)\\s+encoding\\s*=\\s*[\"'][^\"']*[\"']")
    private val DECLARED_ENCODING = Regex("<\\?xml[^>]*encoding\\s*=\\s*[\"']([^\"']+)[\"']")
    private val INVISIBLE_BLOCKS = Regex("(?is)<(head|script|style)\\b.*?</\\1\\s*>")
    private val BLOCK_TAGS = Regex("(?i)</?(p|div|h[1-6]|li|tr|br|section|article|blockquote|pre|table|ul|ol|hr|dt|dd)\\b[^>]*>")
    private val ANY_TAG = Regex("<[^>]*>")

    private val XML_ENTITIES = setOf("amp", "lt", "gt", "quot", "apos")

    private val SKIPPED = setOf("head", "script", "style", "nav", "title", "noscript", "template", "meta", "link")

    private val BLOCK_TAGS_SET = setOf(
        "p", "div", "section", "article", "header", "footer", "main", "aside", "figure", "figcaption",
        "center", "address", "dl", "dt", "dd", "body", "html", "li", "ul", "ol", "blockquote", "pre",
        "table", "tr", "td", "th", "thead", "tbody", "tfoot", "caption", "h1", "h2", "h3", "h4", "h5", "h6",
        "hgroup", "details", "summary", "svg"
    )

    private val ENTITIES = mapOf(
        "nbsp" to 160, "iexcl" to 161, "cent" to 162, "pound" to 163, "curren" to 164, "yen" to 165,
        "brvbar" to 166, "sect" to 167, "uml" to 168, "copy" to 169, "ordf" to 170, "laquo" to 171,
        "not" to 172, "shy" to 173, "reg" to 174, "macr" to 175, "deg" to 176, "plusmn" to 177,
        "sup2" to 178, "sup3" to 179, "acute" to 180, "micro" to 181, "para" to 182, "middot" to 183,
        "cedil" to 184, "sup1" to 185, "ordm" to 186, "raquo" to 187, "frac14" to 188, "frac12" to 189,
        "frac34" to 190, "iquest" to 191, "Agrave" to 192, "Aacute" to 193, "Acirc" to 194, "Atilde" to 195,
        "Auml" to 196, "Aring" to 197, "AElig" to 198, "Ccedil" to 199, "Egrave" to 200, "Eacute" to 201,
        "Ecirc" to 202, "Euml" to 203, "Iacute" to 205, "Ntilde" to 209, "Oacute" to 211, "Ouml" to 214,
        "times" to 215, "Oslash" to 216, "Uacute" to 218, "Uuml" to 220, "szlig" to 223, "agrave" to 224,
        "aacute" to 225, "acirc" to 226, "atilde" to 227, "auml" to 228, "aring" to 229, "aelig" to 230,
        "ccedil" to 231, "egrave" to 232, "eacute" to 233, "ecirc" to 234, "euml" to 235, "igrave" to 236,
        "iacute" to 237, "icirc" to 238, "iuml" to 239, "ntilde" to 241, "ograve" to 242, "oacute" to 243,
        "ocirc" to 244, "otilde" to 245, "ouml" to 246, "divide" to 247, "oslash" to 248, "ugrave" to 249,
        "uacute" to 250, "ucirc" to 251, "uuml" to 252, "yacute" to 253, "yuml" to 255, "OElig" to 338,
        "oelig" to 339, "Scaron" to 352, "scaron" to 353, "fnof" to 402, "circ" to 710, "tilde" to 732,
        "ensp" to 8194, "emsp" to 8195, "thinsp" to 8201, "zwnj" to 8204, "zwj" to 8205, "lrm" to 8206,
        "rlm" to 8207, "ndash" to 8211, "mdash" to 8212, "lsquo" to 8216, "rsquo" to 8217, "sbquo" to 8218,
        "ldquo" to 8220, "rdquo" to 8221, "bdquo" to 8222, "dagger" to 8224, "Dagger" to 8225, "bull" to 8226,
        "hellip" to 8230, "permil" to 8240, "prime" to 8242, "Prime" to 8243, "lsaquo" to 8249,
        "rsaquo" to 8250, "euro" to 8364, "trade" to 8482, "larr" to 8592, "uarr" to 8593, "rarr" to 8594,
        "darr" to 8595, "harr" to 8596, "minus" to 8722, "le" to 8804, "ge" to 8805, "ne" to 8800,
        "infin" to 8734, "asymp" to 8776
    )
}
