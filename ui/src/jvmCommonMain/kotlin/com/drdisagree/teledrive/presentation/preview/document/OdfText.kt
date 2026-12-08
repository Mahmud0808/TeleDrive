package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element

internal class OdfText(
    private val pkg: ZipPackage,
    private val styles: OdfStyles,
    private val out: BlockCollector
) {

    fun blocks(container: Element, depth: Int = 0, headingLevel: Int? = null) {
        for (child in container.children()) {
            if (out.isFull) {
                out.markTruncated()
                return
            }
            runCatching { block(child, depth, headingLevel) }
        }
    }

    fun shapes(container: Element) {
        val (titles, rest) = container.children()
            .partition { it.tag == "frame" && it.attr("class") == "title" }
        for (child in titles + rest) {
            if (out.isFull) {
                out.markTruncated()
                return
            }
            runCatching { shape(child) }
        }
    }

    fun plainText(cell: Element): String {
        val lines = mutableListOf<String>()
        fun walk(element: Element) {
            element.children().forEach { child ->
                when (child.tag) {
                    "p", "h" -> lines += runs(child, mutableListOf()).joinToString("") { it.text }
                    "annotation" -> Unit
                    else -> walk(child)
                }
            }
        }
        walk(cell)
        return lines.joinToString("\n")
    }

    private fun block(element: Element, depth: Int, headingLevel: Int?) {
        when (element.tag) {
            "h" -> paragraph(
                element,
                depth,
                headingLevel
                    ?: element.attr("outline-level")?.toIntOrNull()
                    ?: styles.headingLevel(element.attr("style-name"))
                    ?: 1,
                null
            )

            "p" -> paragraph(
                element,
                depth,
                headingLevel ?: styles.headingLevel(element.attr("style-name")),
                null
            )

            "list" -> list(element, depth, null)
            "table" -> table(element)
            "frame" -> frame(element)
            in SKIPPED_BLOCKS -> Unit
            else -> blocks(element, depth, headingLevel)
        }
    }

    private fun shape(element: Element) {
        when (element.tag) {
            "frame" -> {
                val box = element.child("text-box")
                if (box != null) {
                    blocks(box, 0, if (element.attr("class") == "title") 2 else null)
                } else {
                    frame(element)
                }
            }

            "g" -> shapes(element)
            in SKIPPED_SHAPES -> Unit
            else -> blocks(element)
        }
    }

    private fun paragraph(element: Element, depth: Int, level: Int?, marker: String?) {
        val images = mutableListOf<Element>()
        val runs = runs(element, images)
        if (level != null) {
            out.add(DocBlock.Heading(level.coerceIn(1, 6), runs))
        } else {
            out.add(DocBlock.Paragraph(runs, listMarker = marker, indent = depth))
        }
        images.forEach { runCatching { frame(it) } }
    }

    private fun list(element: Element, depth: Int, inheritedStyle: String?) {
        val style = element.attr("style-name") ?: inheritedStyle
        val numbered = styles.isNumbered(style, depth + 1)
        var counter = 0
        for (item in element.children()) {
            if (out.isFull) return
            if (item.tag != "list-item" && item.tag != "list-header") continue
            item.attr("start-value")?.toIntOrNull()?.let { counter = it - 1 }
            val marker = when {
                item.tag == "list-header" -> null
                numbered -> "${++counter}."
                else -> "•"
            }
            var pending = marker
            for (child in item.children()) {
                when (child.tag) {
                    "p", "h" -> {
                        paragraph(child, depth, null, pending)
                        pending = null
                    }

                    "list" -> list(child, depth + 1, style)
                    else -> block(child, depth, null)
                }
            }
        }
    }

    private fun table(element: Element) {
        val rows = mutableListOf<List<List<TextRun>>>()
        var truncated = false

        fun row(row: Element) {
            val repeat = (row.attr("number-rows-repeated")?.toIntOrNull() ?: 1).coerceAtLeast(1)
            val cells = mutableListOf<List<TextRun>>()
            for (cell in row.children()) {
                if (cell.tag != "table-cell" && cell.tag != "covered-table-cell") continue
                val content = cellRuns(cell)
                val span = (cell.attr("number-columns-repeated")?.toIntOrNull() ?: 1).coerceAtLeast(1)
                val room = DocumentLimits.MAX_COLUMNS - cells.size
                if (span > room) truncated = true
                repeat(minOf(span, room)) { cells += content }
            }
            while (cells.isNotEmpty() && cells.last().isEmpty()) cells.removeAt(cells.lastIndex)
            val times = if (cells.isEmpty()) minOf(repeat, 1) else repeat
            repeat(times) {
                if (rows.size < DocumentLimits.MAX_ROWS) rows += cells else truncated = true
            }
        }

        fun walk(container: Element) {
            container.children().forEach { child ->
                when (child.tag) {
                    "table-row" -> row(child)
                    "table-header-rows", "table-rows", "table-row-group" -> walk(child)
                }
            }
        }

        walk(element)
        while (rows.isNotEmpty() && rows.last().isEmpty()) rows.removeAt(rows.lastIndex)
        if (truncated) out.markTruncated()
        if (rows.isNotEmpty()) out.add(DocBlock.Table(rows))
    }

    private fun cellRuns(cell: Element): List<TextRun> {
        val result = mutableListOf<TextRun>()
        fun walk(element: Element) {
            element.children().forEach { child ->
                when (child.tag) {
                    "p", "h" -> {
                        val runs = runs(child, mutableListOf())
                        if (runs.isNotEmpty()) {
                            if (result.isNotEmpty()) result += TextRun("\n")
                            result += runs
                        }
                    }

                    "annotation" -> Unit
                    else -> walk(child)
                }
            }
        }
        walk(cell)
        return result
    }

    private fun frame(element: Element) {
        for (child in element.children()) {
            when (child.tag) {
                "image" -> {
                    val bytes = child.attr("href")?.let { pkg.image(ZipPackage.resolve("", it)) }
                    if (bytes != null) {
                        out.add(DocBlock.Image(bytes))
                        return
                    }
                }

                "text-box" -> {
                    blocks(child)
                    return
                }

                "table" -> {
                    table(child)
                    return
                }
            }
        }
    }

    private fun runs(element: Element, images: MutableList<Element>): List<TextRun> {
        val sink = mutableListOf<TextRun>()
        inline(element, styles.text(element.attr("style-name")), null, sink, images)
        return tidy(sink)
    }

    private fun inline(
        node: Element,
        style: OdfStyles.TextStyle,
        url: String?,
        sink: MutableList<TextRun>,
        images: MutableList<Element>
    ) {
        val nodes = node.childNodes
        for (index in 0 until nodes.length) {
            val child = nodes.item(index)
            if (child.isText()) {
                appendCollapsed(sink, child.nodeValue.orEmpty().replace(WHITESPACE, " "), style, url)
                continue
            }
            val element = child as? Element ?: continue
            when (element.tag) {
                "span" -> inline(
                    element,
                    styles.text(element.attr("style-name")).over(style),
                    url,
                    sink,
                    images
                )

                "a" -> inline(element, style, safeUrl(element.attr("href")) ?: url, sink, images)
                "s" -> sink += run(
                    " ".repeat((element.attr("c")?.toIntOrNull() ?: 1).coerceIn(1, 100)),
                    style,
                    url
                )

                "tab" -> sink += run("\t", style, url)
                "line-break" -> sink += run("\n", style, url)
                "frame" -> images += element
                in SKIPPED_INLINE -> Unit
                else -> inline(element, style, url, sink, images)
            }
        }
    }

    private fun appendCollapsed(
        sink: MutableList<TextRun>,
        text: String,
        style: OdfStyles.TextStyle,
        url: String?
    ) {
        var value = text
        val last = sink.lastOrNull()?.text?.lastOrNull()
        if (last == null || last == ' ' || last == '\n') value = value.trimStart(' ')
        if (value.isNotEmpty()) sink += run(value, style, url)
    }

    private fun run(text: String, style: OdfStyles.TextStyle, url: String?): TextRun = TextRun(
        text = text,
        bold = style.bold == true,
        italic = style.italic == true,
        underline = style.underline == true,
        strike = style.strike == true,
        monospace = style.monospace == true,
        url = url
    )

    private fun tidy(runs: List<TextRun>): List<TextRun> {
        val merged = mutableListOf<TextRun>()
        runs.forEach { run ->
            val last = merged.lastOrNull()
            if (last != null && last.copy(text = "") == run.copy(text = "")) {
                merged[merged.lastIndex] = last.copy(text = last.text + run.text)
            } else {
                merged += run
            }
        }
        if (merged.isNotEmpty()) {
            merged[merged.lastIndex] = merged.last().let { it.copy(text = it.text.trimEnd(' ')) }
        }
        return merged.filter { it.text.isNotEmpty() }
    }

    private fun safeUrl(href: String?): String? {
        val trimmed = href?.trim() ?: return null
        val lower = trimmed.lowercase()
        return trimmed.takeIf {
            lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("mailto:")
        }
    }

    companion object {
        private val WHITESPACE = Regex("[\\t\\r\\n ]+")

        private val SKIPPED_BLOCKS = setOf(
            "tracked-changes", "sequence-decls", "variable-decls", "user-field-decls",
            "dde-connection-decls", "soft-page-break", "forms", "annotation", "annotation-end",
            "bookmark", "bookmark-start", "bookmark-end", "table-of-content-source",
            "alphabetical-index-source", "illustration-index-source", "user-index-source",
            "object-index-source", "table-index-source", "bibliography-source", "notes",
            "presentation-notes", "page-thumbnail", "calculation-settings", "content-validations",
            "label-ranges", "named-expressions", "database-ranges", "data-pilot-tables"
        )

        private val SKIPPED_SHAPES = setOf("notes", "forms", "par", "seq", "animations")

        private val SKIPPED_INLINE = setOf(
            "note", "annotation", "annotation-end", "bookmark", "bookmark-start", "bookmark-end",
            "reference-mark", "reference-mark-start", "reference-mark-end", "soft-page-break",
            "change", "change-start", "change-end", "toc-mark", "toc-mark-start", "toc-mark-end",
            "alphabetical-index-mark", "alphabetical-index-mark-start", "alphabetical-index-mark-end",
            "user-index-mark", "user-index-mark-start", "user-index-mark-end"
        )
    }
}
