package com.drdisagree.teledrive.data.local

object NameSortKey {

    private val digits = Regex("\\d+")
    private const val NUMBER_WIDTH = 12

    fun of(name: String): String {
        val dot = name.lastIndexOf('.')
        if (dot <= 0) return part(name)
        return part(name.substring(0, dot)) + '\u0000' + part(name.substring(dot + 1))
    }

    private fun part(text: String): String = digits.replace(text.lowercase()) { match ->
        match.value.trimStart('0').ifEmpty { "0" }.padStart(NUMBER_WIDTH, '0')
    }
}
