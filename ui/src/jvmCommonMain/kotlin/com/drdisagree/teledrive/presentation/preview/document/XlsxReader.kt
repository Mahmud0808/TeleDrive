package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.File
import java.io.StringReader
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.xml.parsers.SAXParserFactory
import kotlin.math.floor
import kotlin.math.roundToLong

internal object XlsxReader {

    private const val WORKBOOK = "xl/workbook.xml"
    private const val RELATIONSHIPS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    private val builtInDateFormats = (14..22).toSet() + (45..47).toSet()
    private val dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val dateTimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val epoch1900 = LocalDateTime.of(1899, 12, 30, 0, 0)
    private val epoch1904 = LocalDateTime.of(1904, 1, 1, 0, 0)

    private val features = listOf(
        "http://xml.org/sax/features/external-general-entities" to false,
        "http://xml.org/sax/features/external-parameter-entities" to false,
        "http://apache.org/xml/features/nonvalidating/load-external-dtd" to false
    )

    private class StopParsing : RuntimeException()

    private class Workbook(
        val sharedStrings: List<String>,
        val dateStyles: Set<Int>,
        val date1904: Boolean
    )

    fun read(file: File): List<SheetContent> = ZipPackage(file).use { pkg ->
        val root = pkg.xml(WORKBOOK) ?: error("Missing $WORKBOOK")
        val rels = pkg.relationships(WORKBOOK)
        val workbook = Workbook(
            sharedStrings = runCatching { pkg.bytes("xl/sharedStrings.xml")?.let(::sharedStrings) }.getOrNull().orEmpty(),
            dateStyles = runCatching { pkg.xml("xl/styles.xml")?.let(::dateStyles) }.getOrNull().orEmpty(),
            date1904 = root.child("workbookPr")?.attr("date1904").let { it == "1" || it == "true" }
        )
        root.child("sheets")?.children("sheet").orEmpty().mapNotNull { sheet ->
            val name = sheet.attr("name").orEmpty()
            val id = sheet.attr(RELATIONSHIPS, "id") ?: sheet.attr("id") ?: return@mapNotNull null
            val rel = rels[id]?.takeUnless { it.external } ?: return@mapNotNull null
            if (rel.type == "chartsheet") return@mapNotNull null
            runCatching {
                val bytes = pkg.bytes(rel.target) ?: return@runCatching null
                sheet(name, bytes, workbook)
            }.getOrNull()
        }
    }

    private fun parse(bytes: ByteArray, handler: DefaultHandler) {
        val factory = SAXParserFactory.newInstance().apply { isNamespaceAware = true }
        features.forEach { (name, value) -> runCatching { factory.setFeature(name, value) } }
        val reader = factory.newSAXParser().xmlReader
        reader.entityResolver = org.xml.sax.EntityResolver { _, _ -> InputSource(StringReader("")) }
        reader.contentHandler = handler
        try {
            reader.parse(InputSource(ByteArrayInputStream(bytes)))
        } catch (stop: StopParsing) {
        }
    }

    private fun local(localName: String?, qName: String?): String =
        localName?.takeIf { it.isNotEmpty() } ?: qName.orEmpty().substringAfter(':')

    private fun sharedStrings(bytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inText = false
        var phoneticDepth = 0
        parse(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (local(localName, qName)) {
                    "si" -> current.setLength(0)
                    "rPh" -> phoneticDepth++
                    "t" -> inText = phoneticDepth == 0
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (local(localName, qName)) {
                    "si" -> result += current.toString()
                    "rPh" -> phoneticDepth--
                    "t" -> inText = false
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inText) current.append(ch, start, length)
            }
        })
        return result
    }

    private fun dateStyles(root: Element): Set<Int> {
        val custom = root.child("numFmts")?.children("numFmt").orEmpty().mapNotNull { fmt ->
            val id = fmt.attr("numFmtId")?.toIntOrNull() ?: return@mapNotNull null
            id to isDateFormat(fmt.attr("formatCode").orEmpty())
        }.toMap()
        return root.child("cellXfs")?.children("xf").orEmpty().mapIndexedNotNull { index, xf ->
            val formatId = xf.attr("numFmtId")?.toIntOrNull() ?: return@mapIndexedNotNull null
            index.takeIf { custom[formatId] ?: (formatId in builtInDateFormats) }
        }.toSet()
    }

    private fun isDateFormat(code: String): Boolean {
        val cleaned = code
            .replace(Regex("\"[^\"]*\""), "")
            .replace(Regex("\\[[^]]*]"), "")
            .replace(Regex("\\\\."), "")
            .lowercase()
        return cleaned.any { it in "dmyhs" }
    }

    private fun sheet(name: String, bytes: ByteArray, workbook: Workbook): SheetContent {
        val cells = sortedMapOf<Int, MutableMap<Int, String>>()
        var truncated = false
        var maxColumn = -1
        var row = -1
        var column = -1
        var type: String? = null
        var style: Int? = null
        val value = StringBuilder()
        var capturing = false
        var inInline = false

        parse(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (local(localName, qName)) {
                    "row" -> {
                        row = attributes?.getValue("r")?.toIntOrNull()?.minus(1) ?: (row + 1)
                        column = -1
                        if (row >= DocumentLimits.MAX_ROWS) {
                            truncated = true
                            throw StopParsing()
                        }
                    }
                    "c" -> {
                        val ref = attributes?.getValue("r")
                        column = ref?.let(::columnIndex) ?: (column + 1)
                        ref?.let(::rowIndex)?.let { row = it }
                        type = attributes?.getValue("t")
                        style = attributes?.getValue("s")?.toIntOrNull()
                        value.setLength(0)
                    }
                    "is" -> inInline = true
                    "v" -> capturing = true
                    "t" -> capturing = inInline
                    "rPh" -> capturing = false
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (local(localName, qName)) {
                    "v", "t" -> capturing = false
                    "is" -> inInline = false
                    "c" -> {
                        if (row < 0 || column < 0) return
                        if (column >= DocumentLimits.MAX_COLUMNS) {
                            truncated = true
                            return
                        }
                        val text = cellText(value.toString(), type, style, workbook)
                        if (text.isNotEmpty()) {
                            cells.getOrPut(row) { mutableMapOf() }[column] =
                                if (text.length > DocumentLimits.MAX_CELL_CHARS) {
                                    text.take(DocumentLimits.MAX_CELL_CHARS)
                                } else {
                                    text
                                }
                            if (column > maxColumn) maxColumn = column
                        }
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (capturing) value.append(ch, start, length)
            }
        })

        val lastRow = cells.keys.lastOrNull() ?: -1
        val rows = (0..lastRow).map { index ->
            val values = cells[index]
            List(maxColumn + 1) { col -> values?.get(col).orEmpty() }
        }
        return SheetContent(name = name, rows = rows, truncated = truncated)
    }

    private fun cellText(raw: String, type: String?, style: Int?, workbook: Workbook): String = when (type) {
        "s" -> raw.trim().toIntOrNull()?.let { workbook.sharedStrings.getOrNull(it) }.orEmpty()
        "inlineStr", "str", "e" -> raw
        "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
        else -> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                ""
            } else if (style != null && style in workbook.dateStyles) {
                trimmed.toDoubleOrNull()?.let { date(it, workbook.date1904) } ?: number(trimmed)
            } else {
                number(trimmed)
            }
        }
    }

    private fun number(raw: String): String = runCatching {
        BigDecimal(raw).round(MathContext(15)).stripTrailingZeros().toPlainString()
    }.getOrDefault(raw)

    private fun date(serial: Double, date1904: Boolean): String? = runCatching {
        if (serial < 0 || serial > 2_958_465) return@runCatching null
        val epoch = if (date1904) epoch1904 else epoch1900
        val moment = epoch.plusSeconds((serial * 86_400).roundToLong())
        val fraction = serial - floor(serial)
        when {
            serial < 1 && !date1904 -> moment.format(timeFormat)
            fraction > 1e-9 -> moment.format(dateTimeFormat)
            else -> moment.format(dateFormat)
        }
    }.getOrNull()

    private fun columnIndex(ref: String): Int? {
        var index = 0
        var letters = 0
        for (char in ref) {
            if (!char.isLetter()) break
            index = index * 26 + (char.uppercaseChar() - 'A' + 1)
            letters++
        }
        return if (letters == 0) null else index - 1
    }

    private fun rowIndex(ref: String): Int? =
        ref.dropWhile { it.isLetter() }.toIntOrNull()?.minus(1)
}
