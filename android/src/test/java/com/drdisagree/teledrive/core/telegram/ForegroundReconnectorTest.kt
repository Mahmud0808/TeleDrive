package com.drdisagree.teledrive.core.telegram

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ForegroundReconnectorTest {

    private val scope = TestScope()
    private var state = TelegramConnectionState.CONNECTING
    private var reconnects = 0
    private val reconnector = ForegroundReconnector(scope, { state }) { reconnects++ }

    @Test
    fun `opening the app while still connecting nudges Telegram`() {
        reconnector.onStarted()
        scope.runCurrent()

        assertEquals(1, reconnects)
    }

    @Test
    fun `opening the app while waiting for network nudges Telegram`() {
        state = TelegramConnectionState.WAITING_FOR_NETWORK

        reconnector.onStarted()
        scope.runCurrent()

        assertEquals(1, reconnects)
    }

    @Test
    fun `a connected app is left alone`() {
        state = TelegramConnectionState.READY

        reconnector.onStarted()
        scope.runCurrent()

        assertEquals(0, reconnects)
    }

    @Test
    fun `moving between screens does not nudge again`() {
        reconnector.onStarted()
        reconnector.onStarted()
        reconnector.onStopped()
        scope.runCurrent()

        assertEquals(1, reconnects)
    }

    @Test
    fun `coming back after leaving nudges again`() {
        reconnector.onStarted()
        reconnector.onStopped()
        reconnector.onStarted()
        scope.runCurrent()

        assertEquals(2, reconnects)
    }
}
