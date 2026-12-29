package com.drdisagree.teledrive.core.telegram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramExceptionTest {

    @Test
    fun `a rate limit on a direct request keeps its wait`() {
        val error = TelegramException.from(RATE_LIMIT, LIMITED)

        assertTrue(error.isRateLimit)
        assertEquals(WAIT_SECONDS, error.retryAfterSeconds)
    }

    @Test
    fun `a rate limit on a file transfer arrives as a bad request and still counts`() {
        val error = TelegramException.from(BAD_REQUEST, LIMITED)

        assertTrue(error.isRateLimit)
        assertFalse(error.meansInaccessible)
        assertEquals(WAIT_SECONDS, error.retryAfterSeconds)
    }

    @Test
    fun `other bad requests are not rate limits`() {
        val error = TelegramException.from(BAD_REQUEST, "File not found")

        assertFalse(error.isRateLimit)
        assertTrue(error.meansInaccessible)
        assertNull(error.retryAfterSeconds)
    }

    private companion object {
        const val RATE_LIMIT = 429
        const val BAD_REQUEST = 400
        const val WAIT_SECONDS = 16
        const val LIMITED = "Too Many Requests: retry after 16"
    }
}
