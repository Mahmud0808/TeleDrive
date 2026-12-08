package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element

internal class OdfStyles(roots: List<Element>) {

    data class TextStyle(
        val bold: Boolean? = null,
        val italic: Boolean? = null,
        val underline: Boolean? = null,
        val strike: Boolean? = null,
        val monospace: Boolean? = null
    ) {
        fun over(base: TextStyle): TextStyle = TextStyle(
            bold = bold ?: base.bold,
            italic = italic ?: base.italic,
            underline = underline ?: base.underline,
            strike = strike ?: base.strike,
            monospace = monospace ?: base.monospace
        )
    }

    private class Raw(
        val name: String,
        val displayName: String?,
        val parent: String?,
        val text: TextStyle,
        val font: String?,
        val outlineLevel: Int?
    )

    private val raws = HashMap<String, Raw>()
    private val fonts = HashMap<String, String>()
    private val lists = HashMap<String, Map<Int, Boolean>>()
    private val resolved = HashMap<String, TextStyle>()

    init {
        roots.forEach { root ->
            root.children().forEach { section ->
                when (section.tag) {
                    "font-face-decls" -> section.children("font-face").forEach { face ->
                        val name = face.attr("name") ?: return@forEach
                        fonts[name] = face.attr("font-family")?.trim('\'', '"') ?: name
                    }

                    "styles", "automatic-styles" -> section.children().forEach { style ->
                        runCatching {
                            when (style.tag) {
                                "style" -> parseStyle(style)
                                "list-style" -> parseList(style)
                            }
                        }
                    }
                }
            }
        }
    }

    fun text(name: String?): TextStyle {
        if (name == null) return TextStyle()
        resolved[name]?.let { return it }
        var result = TextStyle()
        var mono: Boolean? = null
        chain(name).forEach { raw ->
            result = result.over(raw.text)
            if (mono == null && raw.font != null) mono = isMono(fonts[raw.font] ?: raw.font)
        }
        val style = result.copy(monospace = result.monospace ?: mono)
        resolved[name] = style
        return style
    }

    fun headingLevel(name: String?): Int? {
        if (name == null) return null
        chain(name).forEach { raw ->
            raw.outlineLevel?.let { return it.coerceIn(1, 6) }
            headingFromName(raw.displayName ?: raw.name.replace("_20_", " "))?.let { return it }
        }
        return null
    }

    fun isNumbered(listStyle: String?, level: Int): Boolean =
        listStyle?.let { lists[it]?.get(level) } ?: false

    private fun chain(name: String): List<Raw> {
        val result = mutableListOf<Raw>()
        var current: String? = name
        while (current != null && result.size < MAX_DEPTH) {
            val raw = raws[current] ?: break
            result += raw
            current = raw.parent
        }
        return result
    }

    private fun parseStyle(style: Element) {
        val name = style.attr("name") ?: return
        val properties = style.child("text-properties")
        raws[name] = Raw(
            name = name,
            displayName = style.attr("display-name"),
            parent = style.attr("parent-style-name"),
            text = TextStyle(
                bold = properties?.attr("font-weight")?.let { weight ->
                    weight == "bold" || (weight.toIntOrNull() ?: 0) >= 600
                },
                italic = properties?.attr("font-style")?.let { it == "italic" || it == "oblique" },
                underline = properties?.attr("text-underline-style")?.let { it != "none" },
                strike = properties?.attr("text-line-through-style")?.let { it != "none" },
                monospace = properties?.attr("font-family")?.let(::isMono)
            ),
            font = properties?.attr("font-name"),
            outlineLevel = style.attr("default-outline-level")?.toIntOrNull()
        )
    }

    private fun parseList(style: Element) {
        val name = style.attr("name") ?: return
        lists[name] = style.children().mapNotNull { level ->
            val number = level.attr("level")?.toIntOrNull() ?: return@mapNotNull null
            val numbered = level.tag == "list-level-style-number" &&
                    !level.attr("num-format").isNullOrEmpty()
            number to numbered
        }.toMap()
    }

    private fun headingFromName(name: String): Int? {
        val trimmed = name.trim()
        if (trimmed.equals("Title", ignoreCase = true)) return 1
        if (trimmed.equals("Subtitle", ignoreCase = true)) return 2
        return HEADING.matchEntire(trimmed)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 6)
    }

    private fun isMono(family: String): Boolean {
        val lower = family.lowercase()
        return MONO_HINTS.any { it in lower }
    }

    companion object {
        private const val MAX_DEPTH = 24
        private val HEADING = Regex("(?i)heading\\s*(\\d)")
        private val MONO_HINTS = listOf(
            "mono", "courier", "consol", "code", "menlo", "monaco", "fixed", "typewriter", "lucida console"
        )
    }
}
