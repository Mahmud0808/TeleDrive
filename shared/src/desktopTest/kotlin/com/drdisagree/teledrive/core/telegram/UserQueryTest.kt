package com.drdisagree.teledrive.core.telegram

import org.junit.Assert.assertEquals
import org.junit.Test

class UserQueryTest {

    @Test
    fun `a username is found however it was typed`() {
        val typed = listOf(
            "someone",
            " @someone ",
            "t.me/someone",
            "https://t.me/someone/",
            "http://www.telegram.me/someone?start=1"
        )

        typed.forEach { assertEquals(it, "someone", UserQuery.normalize(it)) }
    }

    @Test
    fun `an id stays as it is`() {
        assertEquals("123456", UserQuery.normalize(" 123456 "))
    }

    @Test
    fun `nothing typed gives nothing`() {
        assertEquals("", UserQuery.normalize(" @ "))
    }
}
