package com.drdisagree.teledrive.core.files

object Markdown {

    private val BLOCK_PREFIX = Regex("""^\s*(#{1,6}\s+|>\s+|[-*+]\s+\[[ xX]]\s+|[-*+]\s+|\d+[.)]\s+)""")
    private val IMAGE = Regex("""!\[([^\]]*)]\([^)]*\)""")
    private val LINK = Regex("""\[([^\]]+)]\([^)]*\)""")

    // An underscore with a letter or digit on its outer side is part of a name, not a marker.
    private const val WORD = """[\p{L}\p{M}\p{N}_]"""
    private val EMPHASIS = Regex(
        """(\*\*|~~|\*|`)(.+?)\1|(?<!$WORD)(__?)(.+?)\3(?!$WORD)""",
        RegexOption.DOT_MATCHES_ALL
    )

    fun plain(text: String): String {
        var result = text
        var passes = 0

        while (passes++ < MAX_PASSES) {
            val before = result

            result = BLOCK_PREFIX.replace(result, "")
            result = IMAGE.replace(result) { it.groupValues[1] }
            result = LINK.replace(result) { it.groupValues[1] }
            result = EMPHASIS.replace(result) { it.groupValues[MARKED_TEXT] + it.groupValues[UNDERSCORED_TEXT] }

            if (result == before) break
        }

        return result.trim()
    }

    private const val MARKED_TEXT = 2
    private const val UNDERSCORED_TEXT = 4
    private const val MAX_PASSES = 12
}
