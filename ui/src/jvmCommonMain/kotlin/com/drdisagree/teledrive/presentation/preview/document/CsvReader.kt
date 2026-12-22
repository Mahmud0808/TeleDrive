package com.drdisagree.teledrive.presentation.preview.document

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

internal object CsvReader {

    fun read(file: File, delimiter: Char, name: String = file.name): List<SheetContent> {
        val limit = DocumentLimits.MAX_PART_BYTES
        var truncated = file.length() > limit
        var bytes = file.inputStream().use { input ->
            val buffer = ByteArray(minOf(file.length(), limit).toInt())
            var read = 0
            while (read < buffer.size) {
                val count = input.read(buffer, read, buffer.size - read)
                if (count < 0) break
                read += count
            }

            buffer.copyOf(read)
        }

        if (truncated) {
            val lastNewline = bytes.lastIndexOf('\n'.code.toByte())
            if (lastNewline > 0) bytes = bytes.copyOf(lastNewline)
        }

        val text = decode(bytes)
        val separator = if (delimiter == ',') {
            val firstLine = text.substringBefore('\n')
            if (firstLine.count { it == ';' } > firstLine.count { it == ',' }) ';' else ','
        } else {
            delimiter
        }

        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var fieldStarted = false
        var stopped = false

        fun endField() {
            if (row.size < DocumentLimits.MAX_COLUMNS) {
                val value = field.toString()
                if (value.length > DocumentLimits.MAX_CELL_CHARS) {
                    truncated = true
                    row += value.take(DocumentLimits.MAX_CELL_CHARS)
                } else {
                    row += value
                }
            } else {
                truncated = true
            }

            field.clear()
            fieldStarted = false
        }

        fun endRow() {
            endField()
            if (!(row.size == 1 && row[0].isEmpty())) {
                if (rows.size < DocumentLimits.MAX_ROWS) {
                    rows += row
                } else {
                    truncated = true
                    stopped = true
                }
            }

            row = mutableListOf()
        }

        var index = 0
        while (index < text.length && !stopped) {
            val char = text[index]

            if (inQuotes) {
                if (char == '"') {
                    if (index + 1 < text.length && text[index + 1] == '"') {
                        field.append('"')
                        index++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(char)
                }
            } else {
                when (char) {
                    '"' -> if (!fieldStarted && field.isEmpty()) {
                        inQuotes = true
                        fieldStarted = true
                    } else {
                        field.append(char)
                    }

                    separator -> endField()
                    '\r' -> {
                        if (index + 1 < text.length && text[index + 1] == '\n') index++
                        endRow()
                    }

                    '\n' -> endRow()
                    else -> {
                        field.append(char)
                        fieldStarted = true
                    }
                }
            }

            index++
        }

        if (!stopped && (field.isNotEmpty() || fieldStarted || row.isNotEmpty())) endRow()

        return listOf(SheetContent(name = name, rows = rows, truncated = truncated))
    }

    private fun decode(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            val first = bytes[0].toInt() and 0xFF
            val second = bytes[1].toInt() and 0xFF
            if (first == 0xFF && second == 0xFE) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            if (first == 0xFE && second == 0xFF) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }

        val offset = if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xEF &&
            (bytes[1].toInt() and 0xFF) == 0xBB &&
            (bytes[2].toInt() and 0xFF) == 0xBF
        ) 3 else 0
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)

        return runCatching {
            decoder.decode(ByteBuffer.wrap(bytes, offset, bytes.size - offset)).toString()
        }.getOrElse {
            val fallback = runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)
            String(bytes, offset, bytes.size - offset, fallback)
        }
    }
}
