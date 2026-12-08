package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element
import java.io.File

internal object OdsReader {

    fun read(file: File): List<SheetContent> = ZipPackage(file).use { pkg ->
        val content = pkg.xml("content.xml") ?: error("Missing content.xml")
        val spreadsheet = content.child("body")?.child("spreadsheet")
            ?: error("Missing spreadsheet body")
        val text = OdfText(pkg, OdfStyles(emptyList()), BlockCollector())
        spreadsheet.children("table").mapIndexedNotNull { index, table ->
            runCatching { sheet(table, index, text) }.getOrNull()
        }
    }

    private fun sheet(table: Element, index: Int, text: OdfText): SheetContent {
        val rows = mutableListOf<List<String>>()
        var truncated = false
        var stopped = false
        var pendingEmptyRows = 0L

        fun cellText(cell: Element): String {
            val value = text.plainText(cell).ifEmpty {
                cell.attr("value")
                    ?: cell.attr("date-value")
                    ?: cell.attr("time-value")
                    ?: cell.attr("boolean-value")
                    ?: cell.attr("string-value")
                    ?: ""
            }
            if (value.length > DocumentLimits.MAX_CELL_CHARS) {
                truncated = true
                return value.take(DocumentLimits.MAX_CELL_CHARS)
            }
            return value
        }

        fun row(row: Element) {
            val cells = mutableListOf<String>()
            var pendingEmptyCells = 0L
            for (cell in row.children()) {
                if (cell.tag != "table-cell" && cell.tag != "covered-table-cell") continue
                val repeat = (cell.attr("number-columns-repeated")?.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                val value = cellText(cell)
                if (value.isEmpty()) {
                    pendingEmptyCells += repeat
                    continue
                }
                val room = DocumentLimits.MAX_COLUMNS - cells.size
                if (pendingEmptyCells >= room) {
                    truncated = true
                    break
                }
                repeat(pendingEmptyCells.toInt()) { cells += "" }
                pendingEmptyCells = 0
                val left = DocumentLimits.MAX_COLUMNS - cells.size
                if (repeat > left) truncated = true
                repeat(minOf(repeat, left.toLong()).toInt()) { cells += value }
                if (cells.size >= DocumentLimits.MAX_COLUMNS) break
            }
            val repeatRows = (row.attr("number-rows-repeated")?.toLongOrNull() ?: 1L).coerceAtLeast(1L)
            if (cells.isEmpty()) {
                pendingEmptyRows += repeatRows
                return
            }
            val room = DocumentLimits.MAX_ROWS - rows.size
            if (pendingEmptyRows >= room) {
                truncated = true
                stopped = true
                return
            }
            repeat(pendingEmptyRows.toInt()) { rows.add(emptyList()) }
            pendingEmptyRows = 0
            val left = DocumentLimits.MAX_ROWS - rows.size
            if (repeatRows > left) {
                truncated = true
                stopped = true
            }
            repeat(minOf(repeatRows, left.toLong()).toInt()) { rows += cells.toList() }
        }

        fun walk(container: Element) {
            for (child in container.children()) {
                if (stopped) return
                when (child.tag) {
                    "table-row" -> runCatching { row(child) }
                    "table-header-rows", "table-rows", "table-row-group" -> walk(child)
                }
            }
        }

        walk(table)
        return SheetContent(
            name = table.attr("name") ?: "Sheet ${index + 1}",
            rows = rows,
            truncated = truncated
        )
    }
}
