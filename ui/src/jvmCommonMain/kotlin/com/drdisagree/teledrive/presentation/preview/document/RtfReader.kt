package com.drdisagree.teledrive.presentation.preview.document

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.Charset

internal object RtfReader {

    private data class State(
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strike: Boolean = false,
        val skip: Boolean = false,
        val capture: Boolean = false,
        val unicodeSkip: Int = 1,
        val url: String? = null
    )

    fun read(file: File): DocumentContent {
        val limit = DocumentLimits.MAX_PART_BYTES
        val bytes = file.inputStream().use { input ->
            val buffer = ByteArray(minOf(file.length(), limit).toInt())
            var read = 0
            while (read < buffer.size) {
                val count = input.read(buffer, read, buffer.size - read)
                if (count < 0) break
                read += count
            }
            buffer.copyOf(read)
        }
        val source = String(bytes, Charsets.ISO_8859_1)
        require(source.trimStart().startsWith("{\\rtf")) { "Not an RTF document" }
        val out = Parser(source, out = BlockCollector()).parse()
        return if (file.length() > limit) out.copy(truncated = true) else out
    }

    private class Parser(private val source: String, private val out: BlockCollector) {

        private var index = 0
        private var state = State()
        private val stack = ArrayDeque<State>()
        private val runs = mutableListOf<TextRun>()
        private val text = StringBuilder()
        private var textState = State()
        private val pendingBytes = ByteArrayOutputStream()
        private var charset: Charset = windows1252()
        private var skipChars = 0
        private val instruction = StringBuilder()
        private var nextFieldUrl: String? = null

        fun parse(): DocumentContent {
            while (index < source.length && !out.isFull) {
                val char = source[index]
                when (char) {
                    '{' -> {
                        flushBytes()
                        skipChars = 0
                        stack.addLast(state)
                        index++
                        continue
                    }

                    '}' -> {
                        flushBytes()
                        skipChars = 0
                        val closing = state
                        state = stack.removeLastOrNull() ?: state
                        if (closing.capture && !state.capture) {
                            nextFieldUrl = HYPERLINK.find(instruction)?.groupValues?.get(1)
                            instruction.clear()
                        }
                        index++
                    }

                    '\\' -> controlWord()
                    '\r', '\n' -> index++
                    else -> {
                        index++
                        if (skipChars > 0) {
                            skipChars--
                        } else {
                            flushBytes()
                            if (char.code >= 0x20 || char == '\t') emit(char.toString())
                        }
                    }
                }
            }
            flushBytes()
            if (out.isFull) out.markTruncated()
            endParagraph()
            return out.build()
        }

        private fun controlWord() {
            index++
            if (index >= source.length) return
            val next = source[index]
            if (!next.isLetter()) {
                index++
                when (next) {
                    '\'' -> {
                        val hex = source.substring(index, minOf(index + 2, source.length))
                        index += hex.length
                        if (skipChars > 0) {
                            skipChars--
                            return
                        }
                        hex.toIntOrNull(16)?.let { if (!state.skip) pendingBytes.write(it) }
                    }

                    '\\', '{', '}' -> literal(next.toString())
                    '~' -> literal("\u00A0")
                    '_' -> literal("-")
                    '-' -> Unit
                    '*' -> state = state.copy(skip = true)
                    '\r', '\n' -> {
                        flushBytes()
                        endParagraph()
                    }
                }
                return
            }
            val start = index
            while (index < source.length && source[index].isLetter()) index++
            val word = source.substring(start, index)
            val paramStart = index
            if (index < source.length && source[index] == '-') index++
            while (index < source.length && source[index].isDigit()) index++
            val param = source.substring(paramStart, index).toIntOrNull()
            if (index < source.length && source[index] == ' ') index++
            handle(word, param)
        }

        private fun literal(value: String) {
            if (skipChars > 0) {
                skipChars--
                return
            }
            flushBytes()
            emit(value)
        }

        private fun handle(word: String, param: Int?) {
            if (word != "u") flushBytes()
            if (word != "u") skipChars = 0
            if (word in DESTINATIONS) {
                state = state.copy(skip = true)
                return
            }
            when (word) {
                "fldinst" -> state = state.copy(capture = true, skip = true)
                "fldrslt" -> state = state.copy(url = nextFieldUrl)
                "field" -> nextFieldUrl = null
                "ansicpg" -> param?.let { charset = codepage(it) }
                "uc" -> state = state.copy(unicodeSkip = (param ?: 1).coerceAtLeast(0))
                "u" -> {
                    flushBytes()
                    val code = param ?: return
                    val value = if (code < 0) code + 65536 else code
                    if (!state.skip) emit(value.toChar().toString())
                    skipChars = state.unicodeSkip
                }

                "par", "sect", "page", "row" -> endParagraph()
                "line" -> emit("\n")
                "tab", "cell" -> emit("\t")
                "emdash" -> emit("\u2014")
                "endash" -> emit("\u2013")
                "bullet" -> emit("\u2022")
                "lquote" -> emit("\u2018")
                "rquote" -> emit("\u2019")
                "ldblquote" -> emit("\u201C")
                "rdblquote" -> emit("\u201D")
                "emspace", "enspace", "qmspace" -> emit(" ")
                "b" -> state = state.copy(bold = param != 0)
                "i" -> state = state.copy(italic = param != 0)
                "ul", "ulw", "uld", "uldb", "ulth", "uldash", "ulwave" -> state = state.copy(underline = param != 0)
                "ulnone" -> state = state.copy(underline = false)
                "strike", "striked" -> state = state.copy(strike = param != 0)
                "plain" -> state = state.copy(bold = false, italic = false, underline = false, strike = false)
            }
        }

        private fun emit(value: String) {
            if (state.capture) {
                instruction.append(value)
                return
            }
            if (state.skip) return
            if (text.isNotEmpty() && !sameFormat(textState, state)) flushText()
            if (text.isEmpty()) textState = state
            text.append(value)
        }

        private fun flushBytes() {
            if (pendingBytes.size() == 0) return
            val decoded = String(pendingBytes.toByteArray(), charset)
            pendingBytes.reset()
            emit(decoded)
        }

        private fun flushText() {
            if (text.isEmpty()) return
            runs += TextRun(
                text = text.toString(),
                bold = textState.bold,
                italic = textState.italic,
                underline = textState.underline,
                strike = textState.strike,
                url = textState.url
            )
            text.clear()
        }

        private fun endParagraph() {
            flushText()
            val trimmed = runs.toMutableList()
            if (trimmed.isNotEmpty()) {
                trimmed[0] = trimmed.first().let { it.copy(text = it.text.trimStart(' ')) }
                trimmed[trimmed.lastIndex] = trimmed.last().let { it.copy(text = it.text.trimEnd()) }
            }
            runs.clear()
            val result = trimmed.filter { it.text.isNotEmpty() }
            if (result.isNotEmpty()) out.add(DocBlock.Paragraph(result))
        }

        private fun sameFormat(a: State, b: State): Boolean =
            a.bold == b.bold && a.italic == b.italic && a.underline == b.underline &&
                    a.strike == b.strike && a.url == b.url

        private fun codepage(number: Int): Charset {
            val names = when (number) {
                65001 -> listOf("UTF-8")
                10000 -> listOf("x-MacRoman", "MacRoman")
                932 -> listOf("Shift_JIS", "windows-31j")
                936 -> listOf("GBK", "windows-936")
                949 -> listOf("x-windows-949", "EUC-KR")
                950 -> listOf("Big5", "x-windows-950")
                else -> listOf("windows-$number", "cp$number")
            }
            return names.firstNotNullOfOrNull { name -> runCatching { Charset.forName(name) }.getOrNull() }
                ?: windows1252()
        }

        private fun windows1252(): Charset =
            runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)
    }

    private val HYPERLINK = Regex("HYPERLINK\\s+\"((?:https?://|mailto:)[^\"]+)\"", RegexOption.IGNORE_CASE)

    private val DESTINATIONS = setOf(
        "fonttbl", "colortbl", "stylesheet", "info", "pict", "header", "headerl", "headerr", "headerf",
        "footer", "footerl", "footerr", "footerf", "listtable", "listoverridetable", "themedata",
        "colorschememapping", "latentstyles", "datastore", "xmlnstbl", "generator", "object", "objdata",
        "filetbl", "revtbl", "rsidtbl", "mmathPr", "pgdsctbl", "nonshppict", "footnote", "annotation",
        "atnid", "atnauthor", "xe", "tc", "sp", "sn", "sv", "bkmkstart", "bkmkend", "userprops",
        "docvar", "wgrffmtfilter", "listpicture", "fchars", "lchars", "operator", "author", "title",
        "subject", "keywords", "comment", "doccomm", "company", "manager", "category", "template"
    )
}
