package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.core.common.AppError
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PendingForwardsTest {

    @Test
    fun `outcomes recorded before waiting are kept`() = runBlocking {
        val tracker = PendingForwards(TIMEOUT_MS)
        tracker.recordSuccess(PENDING_FIRST)
        tracker.recordFailure(PENDING_SECOND, AppError.RateLimited(RETRY_SECONDS))

        val result = tracker.await(
            mapOf(PENDING_FIRST to SOURCE_FIRST, PENDING_SECOND to SOURCE_SECOND)
        )

        assertEquals(setOf(SOURCE_FIRST), result.confirmed)
        assertEquals(setOf(SOURCE_SECOND), result.failed)
        assertEquals(emptySet<Long>(), result.unconfirmed)
        assertEquals(AppError.RateLimited(RETRY_SECONDS), result.error)
    }

    @Test
    fun `outcomes arriving while waiting resolve all pending ids`() = runBlocking {
        val tracker = PendingForwards(TIMEOUT_MS)
        val pending = (1..BATCH_COUNT).associate { index ->
            (PENDING_BASE + index) to (SOURCE_BASE + index)
        }

        val waiting = async(start = CoroutineStart.UNDISPATCHED) { tracker.await(pending) }
        assertFalse(waiting.isCompleted)

        for (index in 1..BATCH_COUNT) {
            if (index % 2 == 0) {
                tracker.recordSuccess(PENDING_BASE + index)
            } else {
                tracker.recordFailure(PENDING_BASE + index, AppError.TelegramError(BAD_REQUEST, "fail"))
            }
        }

        val result = waiting.await()
        val expectedOk = (1..BATCH_COUNT).filter { it % 2 == 0 }.map { SOURCE_BASE + it }.toSet()
        val expectedFail = (1..BATCH_COUNT).filter { it % 2 != 0 }.map { SOURCE_BASE + it }.toSet()
        assertEquals(expectedOk, result.confirmed)
        assertEquals(expectedFail, result.failed)
        assertEquals(emptySet<Long>(), result.unconfirmed)
        assertEquals(AppError.TelegramError(BAD_REQUEST, "fail"), result.error)
    }

    @Test
    fun `timed out messages are reported as unconfirmed instead of failed`() = runBlocking {
        val tracker = PendingForwards(SHORT_TIMEOUT_MS)
        tracker.recordSuccess(oldMessageId = 1L)

        val result = tracker.await(mapOf(1L to SOURCE_FIRST, 2L to SOURCE_SECOND))

        assertEquals(setOf(SOURCE_FIRST), result.confirmed)
        assertEquals(emptySet<Long>(), result.failed)
        assertEquals(setOf(SOURCE_SECOND), result.unconfirmed)
    }

    private companion object {
        const val TIMEOUT_MS = 2_000L
        const val SHORT_TIMEOUT_MS = 50L
        const val BATCH_COUNT = 100
        const val PENDING_BASE = 5_000L
        const val SOURCE_BASE = 1_000L
        const val PENDING_FIRST = 100L
        const val PENDING_SECOND = 101L
        const val SOURCE_FIRST = 10L
        const val SOURCE_SECOND = 20L
        const val RETRY_SECONDS = 7
        const val BAD_REQUEST = 400
    }
}
