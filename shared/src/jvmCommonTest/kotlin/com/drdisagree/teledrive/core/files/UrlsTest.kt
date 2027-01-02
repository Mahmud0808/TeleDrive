package com.drdisagree.teledrive.core.files

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlsTest {

    @Test
    fun `a Bangla full stop after a link is not part of it`() {
        assertEquals(listOf("https://example.com/a"), Urls.all("দেখুন https://example.com/a। ধন্যবাদ"))
    }

    @Test
    fun `a double danda after a link is not part of it`() {
        assertEquals(listOf("https://example.com/a"), Urls.all("দেখুন https://example.com/a॥ ধন্যবাদ"))
    }

    @Test
    fun `other marks after a link are not part of it`() {
        for (mark in listOf(".", ",", ";", ":")) {
            assertEquals(listOf("https://example.com/a"), Urls.all("See https://example.com/a$mark thanks"))
        }
    }

    @Test
    fun `a link with no mark after it is unchanged`() {
        assertEquals(listOf("https://example.com/a"), Urls.all("See https://example.com/a now"))
    }

    @Test
    fun `a www link drops the Bangla full stop`() {
        assertEquals(listOf("www.example.com"), Urls.all("দেখুন www.example.com।"))
    }

    @Test
    fun `two links in one sentence are both found`() {
        assertEquals(
            listOf("https://example.com/a", "https://example.com/b"),
            Urls.all("দেখুন https://example.com/a, https://example.com/b।")
        )
    }

    @Test
    fun `Bangla text in the path is kept whole`() {
        val url = "https://bn.wikipedia.org/wiki/বাংলা_ভাষা"

        assertEquals(listOf(url), Urls.all("পড়ুন $url। ধন্যবাদ"))
    }

    @Test
    fun `a note holding only a link drops the Bangla full stop`() {
        assertEquals("https://example.com/a", Urls.sole("https://example.com/a।"))
    }
}
