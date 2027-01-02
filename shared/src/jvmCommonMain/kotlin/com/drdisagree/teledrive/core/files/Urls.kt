package com.drdisagree.teledrive.core.files

object Urls {

    val PATTERN = Regex("""(?:https?://|www\.)[^\s<>"')\]]+""", RegexOption.IGNORE_CASE)

    fun all(text: String): List<String> =
        PATTERN.findAll(text).map { trimTrailingMarks(it.value) }.toList()

    fun sole(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        return PATTERN.matchEntire(trimmed)?.value?.let(::trimTrailingMarks)
    }

    // Includes the danda and double danda, which end sentences in Bangla and Hindi.
    fun trimTrailingMarks(url: String): String = url.trimEnd('.', ',', ';', ':', '।', '॥')

    fun normalize(url: String): String =
        if (url.startsWith("http", ignoreCase = true)) url else "https://$url"
}
