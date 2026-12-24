package com.drdisagree.teledrive.core.files

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTest {

    @Test
    fun `underscores inside words are kept`() {
        val names = listOf(
            "set MAX_UPLOAD_SIZE today",
            "photo_2024_01_02.jpg",
            "call my__private__name here",
            "আমার_ফাইল_নাম"
        )

        for (name in names) assertEquals(name, Markdown.plain(name))
    }

    @Test
    fun `emphasis around words is stripped`() {
        val cases = mapOf(
            "**bold** and _it_ and *it*" to "bold and it and it",
            "__strong__, _soft_." to "strong, soft.",
            """(_aside_) "_quoted_"""" to """(aside) "quoted"""",
            "_বাংলা_। **আমার** *বই*" to "বাংলা। আমার বই",
            "_read MAX_SIZE first_" to "read MAX_SIZE first",
            "**_both_** ~~gone~~ `code`" to "both gone code"
        )

        for ((markdown, plain) in cases) assertEquals(plain, Markdown.plain(markdown))
    }
}
