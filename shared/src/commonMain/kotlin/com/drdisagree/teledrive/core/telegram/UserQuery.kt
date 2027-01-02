package com.drdisagree.teledrive.core.telegram

object UserQuery {

    private val linkPrefix = Regex("^(https?://)?(www\\.)?(t|telegram)\\.me/", RegexOption.IGNORE_CASE)

    fun normalize(input: String): String =
        input.trim()
            .replace(linkPrefix, "")
            .removePrefix("@")
            .substringBefore('?')
            .trim('/', ' ')
}
