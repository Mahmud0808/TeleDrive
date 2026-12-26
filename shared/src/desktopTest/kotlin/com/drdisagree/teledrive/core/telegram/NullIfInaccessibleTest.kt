package com.drdisagree.teledrive.core.telegram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class NullIfInaccessibleTest {

    @Test
    fun `an answer is passed on`() {
        assertEquals("drive", nullIfInaccessible { "drive" })
    }

    @Test
    fun `a chat the account cannot open is left out`() {
        for (code in INACCESSIBLE_CODES) {
            assertNull(nullIfInaccessible<String> { throw TelegramException(code, "Can't access the chat") })
        }
    }

    @Test
    fun `an unfinished lookup is never taken for a missing drive`() {
        for (code in UNFINISHED_CODES) {
            assertThrows(TelegramException::class.java) {
                nullIfInaccessible<String> { throw TelegramException(code, "No answer") }
            }
        }
    }

    private companion object {
        val INACCESSIBLE_CODES = listOf(400, 403, 404, 406)
        val UNFINISHED_CODES = listOf(401, 408, 429, 500)
    }
}
