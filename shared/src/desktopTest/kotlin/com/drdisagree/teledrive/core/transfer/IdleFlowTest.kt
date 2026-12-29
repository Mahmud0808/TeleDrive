package com.drdisagree.teledrive.core.transfer

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleFlowTest {

    private val timeout = 100.milliseconds
    private val silence = timeout * 5

    private val slow = flow {
        delay(silence)
        emit("done")
    }

    @Test
    fun `a silent flow fails once the timeout passes`() = runBlocking {
        val result = runCatching { slow.guarded { false }.first() }

        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun `silence during a rate limit is not a stall`() = runBlocking {
        assertEquals("done", slow.guarded { true }.first())
    }

    private fun Flow<String>.guarded(isHeld: () -> Boolean) =
        failWhenIdle(timeout, isHeld) { IllegalStateException("stalled") }
}
