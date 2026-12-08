package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element
import java.io.File

internal object DocxReader {

    private const val DOCUMENT = "word/document.xml"

    private val monoFonts = listOf(
        "courier", "consolas", "menlo", "monaco", "source code", "jetbrains mono", "lucida console"
    )

    private val wrappers = setOf("sdt", "sdtContent", "customXml", "smartTag", "ins", "moveTo", "fldSimple")

    private data class Level(val format: String, val text: String, val start: Int)

    private class Context(
        val pkg: ZipPackage,
        val rels: Map<String, ZipPackage.Relationship>,
        val headingStyles: Map<String, Int>,
        val monoStyles: Set<String>,
        val numbering: Map<String, Map<Int, Level>>,
        val collector: BlockCollector
    ) {
        val counters = mutableMapOf<String, IntArray>()
    }

    fun read(file: File): DocumentContent = ZipPackage(file).use { pkg ->
        val root = pkg.xml(DOCUMENT) ?: error("Missing $DOCUMENT")
        val styles = runCatching { pkg.xml("word/styles.xml") }.getOrNull()
        val context = Context(
            pkg = pkg,
            rels = runCatching { pkg.relationships(DOCUMENT) }.getOrDefault(emptyMap()),
            headingStyles = styles?.let { runCatching { headingStyles(it) }.getOrNull() }.orEmpty(),
            monoStyles = styles?.let { runCatching { monoStyles(it) }.getOrNull() }.orEmpty(),
            numbering = runCatching { pkg.xml("word/numbering.xml")?.let(::numbering) }.getOrNull().orEmpty(),
            collector = BlockCollector()
        )
        val body = root.child("body") ?: error("Missing body")
        walkBody(body, context)
        context.collector.build()
    }

    private fun walkBody(container: Element, context: Context) {
        for (element in container.children()) {
            if (context.collector.isFull) {
                context.collector.markTruncated()
                return
            }
            when (element.tag) {
                "p" -> runCatching { paragraph(element, context) }
                "tbl" -> runCatching { context.collector.add(table(element, context)) }
                in wrappers -> walkBody(element, context)
            }
        }
    }

    private fun paragraph(p: Element, context: Context) {
        val props = p.child("pPr")
        val styleId = props?.child("pStyle")?.attr("val")
        val outline = props?.child("outlineLvl")?.attr("val")?.toIntOrNull()
        val level = styleId?.let { context.headingStyles[it] } ?: outline?.let { it + 1 }?.takeIf { it in 1..6 }
        val styleMono = styleId != null && styleId in context.monoStyles
        val runs = runs(p, context, styleMono)
        val images = images(p, context)
        if (level != null) {
            context.collector.add(DocBlock.Heading(level.coerceIn(1, 6), runs))
        } else {
            val numPr = props?.child("numPr")
            val numId = numPr?.child("numId")?.attr("val")
            val ilvl = numPr?.child("ilvl")?.attr("val")?.toIntOrNull() ?: 0
            val marker = if (numId != null && numId != "0") marker(numId, ilvl, context) else null
            if (runs.isNotEmpty() || marker != null) {
                context.collector.add(
                    DocBlock.Paragraph(
                        runs = runs,
                        listMarker = marker,
                        indent = if (marker != null) ilvl.coerceAtLeast(0) else 0,
                        preformatted = styleMono && runs.all { it.monospace }
                    )
                )
            }
        }
        images.forEach { context.collector.add(DocBlock.Image(it)) }
    }

    private fun runs(p: Element, context: Context, styleMono: Boolean): List<TextRun> {
        val result = mutableListOf<TextRun>()
        fun walk(element: Element, url: String?) {
            for (child in element.children()) {
                when (child.tag) {
                    "r" -> run(child, url, styleMono)?.let { result += it }
                    "hyperlink" -> {
                        val id = child.attr("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                            ?: child.attr("id")
                        val target = id?.let { context.rels[it] }?.takeIf { it.external }?.target
                        walk(child, target ?: url)
                    }
                    "pPr", "rPr" -> Unit
                    else -> walk(child, url)
                }
            }
        }
        walk(p, null)
        return merge(result)
    }

    private fun run(r: Element, url: String?, styleMono: Boolean): TextRun? {
        val props = r.child("rPr")
        val text = StringBuilder()
        for (child in r.children()) {
            when (child.tag) {
                "t" -> text.append(child.textContent)
                "tab", "ptab" -> text.append('\t')
                "br", "cr" -> text.append('\n')
                "noBreakHyphen" -> text.append('-')
            }
        }
        if (text.isEmpty()) return null
        val font = props?.child("rFonts")?.let { it.attr("ascii") ?: it.attr("hAnsi") }?.lowercase()
        val mono = font?.let { name -> monoFonts.any { name.startsWith(it) } } ?: styleMono
        return TextRun(
            text = text.toString(),
            bold = props.flag("b"),
            italic = props.flag("i"),
            underline = props?.child("u")?.let { it.attr("val") != "none" } == true,
            strike = props.flag("strike") || props.flag("dstrike"),
            monospace = mono,
            url = url
        )
    }

    private fun Element?.flag(tag: String): Boolean {
        val element = this?.child(tag) ?: return false
        val value = element.attr("val") ?: return true
        return value != "0" && value != "false" && value != "off"
    }

    private fun merge(runs: List<TextRun>): List<TextRun> {
        val merged = mutableListOf<TextRun>()
        for (run in runs) {
            val last = merged.lastOrNull()
            if (last != null && last.copy(text = "") == run.copy(text = "")) {
                merged[merged.lastIndex] = last.copy(text = last.text + run.text)
            } else {
                merged += run
            }
        }
        return merged
    }

    private fun images(p: Element, context: Context): List<ByteArray> {
        val ids = p.descendants("blip").mapNotNull { blip ->
            blip.attr("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "embed")
                ?: blip.attr("embed")
        } + p.descendants("imagedata").mapNotNull { data ->
            data.attr("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                ?: data.attr("id")
        }
        return ids.distinct().mapNotNull { id ->
            val rel = context.rels[id]?.takeUnless { it.external } ?: return@mapNotNull null
            runCatching { context.pkg.image(rel.target) }.getOrNull()
        }
    }

    private fun table(tbl: Element, context: Context): DocBlock.Table {
        val rows = tbl.children("tr").take(DocumentLimits.MAX_ROWS).map { tr ->
            cells(tr).take(DocumentLimits.MAX_COLUMNS).map { tc -> cell(tc, context) }
        }
        return DocBlock.Table(rows)
    }

    private fun cells(tr: Element): List<Element> {
        val result = mutableListOf<Element>()
        for (child in tr.children()) {
            when (child.tag) {
                "tc" -> result += child
                in wrappers -> result += cells(child)
            }
        }
        return result
    }

    private fun cell(tc: Element, context: Context): List<TextRun> {
        val result = mutableListOf<TextRun>()
        fun collect(container: Element) {
            for (child in container.children()) {
                when (child.tag) {
                    "p" -> {
                        val runs = runs(child, context, false)
                        if (runs.isNotEmpty()) {
                            if (result.isNotEmpty()) result += TextRun("\n")
                            result += runs
                        }
                    }
                    "tbl" -> child.children("tr").forEach { tr -> cells(tr).forEach { collect(it) } }
                    in wrappers -> collect(child)
                }
            }
        }
        collect(tc)
        return merge(result)
    }

    private fun marker(numId: String, ilvl: Int, context: Context): String? {
        val levels = context.numbering[numId]
        val level = levels?.get(ilvl) ?: return "•"
        if (level.format == "none") return null
        if (level.format == "bullet") return "•"
        val counters = context.counters.getOrPut(numId) { IntArray(9) }
        val index = ilvl.coerceIn(0, 8)
        counters[index] = if (counters[index] == 0) level.start else counters[index] + 1
        for (deeper in index + 1 until counters.size) counters[deeper] = 0
        val text = level.text.ifEmpty { "%${index + 1}." }
        return Regex("%([1-9])").replace(text) { match ->
            val target = match.groupValues[1].toInt() - 1
            val targetLevel = levels?.get(target) ?: level
            val value = if (target == index) counters[index] else counters.getOrElse(target) { 0 }.coerceAtLeast(targetLevel.start)
            format(value, targetLevel.format)
        }
    }

    private fun format(value: Int, format: String): String = when (format) {
        "lowerLetter" -> letters(value).lowercase()
        "upperLetter" -> letters(value)
        "lowerRoman" -> roman(value).lowercase()
        "upperRoman" -> roman(value)
        "decimalZero" -> value.toString().padStart(2, '0')
        else -> value.toString()
    }

    private fun letters(value: Int): String {
        if (value <= 0) return value.toString()
        val letter = 'A' + (value - 1) % 26
        return letter.toString().repeat((value - 1) / 26 + 1)
    }

    private fun roman(value: Int): String {
        if (value <= 0 || value >= 4000) return value.toString()
        val numerals = listOf(
            1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC",
            50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I"
        )
        var rest = value
        val builder = StringBuilder()
        for ((amount, numeral) in numerals) {
            while (rest >= amount) {
                builder.append(numeral)
                rest -= amount
            }
        }
        return builder.toString()
    }

    private fun headingStyles(root: Element): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        for (style in root.children("style")) {
            if (style.attr("type") != "paragraph") continue
            val id = style.attr("styleId") ?: continue
            val name = style.child("name")?.attr("val")?.lowercase()?.trim().orEmpty()
            val outline = style.child("pPr")?.child("outlineLvl")?.attr("val")?.toIntOrNull()
            val level = when {
                name == "title" -> 1
                name == "subtitle" -> 2
                name.startsWith("heading ") -> name.removePrefix("heading ").trim().toIntOrNull()
                outline != null && outline in 0..5 -> outline + 1
                else -> null
            }
            if (level != null) result[id] = level.coerceIn(1, 6)
        }
        return result
    }

    private fun monoStyles(root: Element): Set<String> = root.children("style").mapNotNull { style ->
        val id = style.attr("styleId") ?: return@mapNotNull null
        val font = style.child("rPr")?.child("rFonts")?.let { it.attr("ascii") ?: it.attr("hAnsi") }?.lowercase()
            ?: return@mapNotNull null
        id.takeIf { monoFonts.any { font.startsWith(it) } }
    }.toSet()

    private fun numbering(root: Element): Map<String, Map<Int, Level>> {
        val abstract = root.children("abstractNum").mapNotNull { node ->
            val id = node.attr("abstractNumId") ?: return@mapNotNull null
            id to levels(node)
        }.toMap()
        return root.children("num").mapNotNull { num ->
            val numId = num.attr("numId") ?: return@mapNotNull null
            val abstractId = num.child("abstractNumId")?.attr("val") ?: return@mapNotNull null
            val base = abstract[abstractId] ?: return@mapNotNull null
            val overrides = num.children("lvlOverride").mapNotNull { override ->
                val ilvl = override.attr("ilvl")?.toIntOrNull() ?: return@mapNotNull null
                val lvl = override.child("lvl")?.let(::level)
                val start = override.child("startOverride")?.attr("val")?.toIntOrNull()
                val current = lvl ?: base[ilvl] ?: return@mapNotNull null
                ilvl to if (start != null) current.copy(start = start) else current
            }.toMap()
            numId to base + overrides
        }.toMap()
    }

    private fun levels(abstractNum: Element): Map<Int, Level> = abstractNum.children("lvl").mapNotNull { lvl ->
        val ilvl = lvl.attr("ilvl")?.toIntOrNull() ?: return@mapNotNull null
        ilvl to level(lvl)
    }.toMap()

    private fun level(lvl: Element): Level = Level(
        format = lvl.child("numFmt")?.attr("val") ?: "decimal",
        text = lvl.child("lvlText")?.attr("val").orEmpty(),
        start = lvl.child("start")?.attr("val")?.toIntOrNull() ?: 1
    )
}
