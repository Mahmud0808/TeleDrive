package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.ForwardSavedPlan
import com.drdisagree.teledrive.domain.model.ForwardSavedResult
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedMessagesForwardControllerTest {

    @Test
    fun `active scope delivers result through screen message and clears selection`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val shown = CompletableDeferred<UiText>()
        val notices = UserNotices()
        val noticeReceived = async(start = CoroutineStart.UNDISPATCHED) { notices.messages.first() }
        var startedCalls = 0
        var forwardCalls = 0
        val repository = object : FileRepository by unused() {
            override suspend fun planForwardToSavedMessages(ids: List<String>) =
                ForwardSavedPlan(ids, eligible = 1)

            override suspend fun forwardToSavedMessages(ids: List<String>): AppResult<ForwardSavedResult> {
                forwardCalls++
                return AppResult.Success(ForwardSavedResult(forwarded = 1))
            }
        }
        val controller = SavedMessagesForwardController(
            scope = scope,
            fileRepository = repository,
            notices = notices,
            show = { shown.complete(it) },
            onStarted = { startedCalls++ }
        )

        try {
            controller.request(listOf("f1"))

            val message = withTimeout(TIMEOUT_MS) { shown.await() }
            assertEquals(1, forwardCalls)
            assertEquals(1, startedCalls)
            assertFalse(noticeReceived.isCompleted)
            assertTrue(message is UiText.Plain)
            assertTrue((message as UiText.Plain).value.contains("1"))
        } finally {
            noticeReceived.cancel()
            scope.cancel()
        }
    }

    @Test
    fun `cancelling scope while forwarding posts notice instead of screen message`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var forwardCalls = 0
        var shownCalls = 0
        val repository = object : FileRepository by unused() {
            override suspend fun planForwardToSavedMessages(ids: List<String>) =
                ForwardSavedPlan(ids, eligible = 1)

            override suspend fun forwardToSavedMessages(ids: List<String>): AppResult<ForwardSavedResult> {
                forwardCalls++
                started.complete(Unit)
                release.await()
                return AppResult.Success(ForwardSavedResult(forwarded = 1))
            }
        }
        val notices = UserNotices()
        val controller = SavedMessagesForwardController(
            scope = scope,
            fileRepository = repository,
            notices = notices,
            show = { shownCalls++ }
        )
        val received = async(start = CoroutineStart.UNDISPATCHED) { notices.messages.first() }

        controller.request(listOf("f1"))
        started.await()
        scope.cancel()
        release.complete(Unit)

        val notice = withTimeout(TIMEOUT_MS) { received.await() }
        assertEquals(1, forwardCalls)
        assertEquals(0, shownCalls)
        assertTrue(notice is UiText.Plain)
        assertTrue((notice as UiText.Plain).value.contains("1"))
    }

    @Test
    fun `double request during preparation sends once`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val planStarted = CompletableDeferred<Unit>()
        val planRelease = CompletableDeferred<Unit>()
        val shown = CompletableDeferred<UiText>()
        var forwardCalls = 0
        val repository = object : FileRepository by unused() {
            override suspend fun planForwardToSavedMessages(ids: List<String>): ForwardSavedPlan {
                planStarted.complete(Unit)
                planRelease.await()
                return ForwardSavedPlan(ids, eligible = 1)
            }

            override suspend fun forwardToSavedMessages(ids: List<String>): AppResult<ForwardSavedResult> {
                forwardCalls++
                return AppResult.Success(ForwardSavedResult(forwarded = 1))
            }
        }
        val controller = SavedMessagesForwardController(
            scope = scope,
            fileRepository = repository,
            notices = UserNotices(),
            show = { shown.complete(it) }
        )

        try {
            controller.request(listOf("f1"))
            planStarted.await()
            controller.request(listOf("f1"))
            planRelease.complete(Unit)

            withTimeout(TIMEOUT_MS) { shown.await() }
            assertEquals(1, forwardCalls)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `dismissing confirmation keeps selection intact and confirming clears it`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val shown = CompletableDeferred<UiText>()
        var startedCalls = 0
        var forwardCalls = 0
        val repository = object : FileRepository by unused() {
            override suspend fun planForwardToSavedMessages(ids: List<String>) =
                ForwardSavedPlan(ids, eligible = 2)

            override suspend fun forwardToSavedMessages(ids: List<String>): AppResult<ForwardSavedResult> {
                forwardCalls++
                return AppResult.Success(ForwardSavedResult(forwarded = 2))
            }
        }
        val controller = SavedMessagesForwardController(
            scope = scope,
            fileRepository = repository,
            notices = UserNotices(),
            show = { shown.complete(it) },
            onStarted = { startedCalls++ }
        )

        try {
            controller.request(listOf("f1", "f2"))
            withTimeout(TIMEOUT_MS) { controller.confirm.first { it != null } }
            assertEquals(0, startedCalls)
            assertEquals(0, forwardCalls)

            controller.dismiss()
            assertEquals(0, startedCalls)
            assertEquals(0, forwardCalls)

            controller.request(listOf("f1", "f2"))
            withTimeout(TIMEOUT_MS) { controller.confirm.first { it != null } }
            controller.confirm()

            withTimeout(TIMEOUT_MS) { shown.await() }
            assertEquals(1, startedCalls)
            assertEquals(1, forwardCalls)
        } finally {
            scope.cancel()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
