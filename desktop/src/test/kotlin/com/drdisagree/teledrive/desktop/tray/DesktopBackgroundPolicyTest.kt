package com.drdisagree.teledrive.desktop.tray

import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.desktop.publish.GatedPublishing
import com.drdisagree.teledrive.desktop.publish.unused
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopBackgroundPolicyTest {

    private val publishing = GatedPublishing()
    private val transfers = MutableStateFlow(0)
    private val policy = DesktopBackgroundPolicy(
        settingsRepository = publishing.settings,
        transferRepository = object : TransferRepository by unused() {
            override fun observeActiveCount(chatId: Long?): Flow<Int> = transfers
        },
        publishScheduler = publishing.scheduler,
        streamServer = LocalStreamServer()
    )

    @After
    fun tearDown() = publishing.close()

    @Test
    fun staysRunningUntilCaptionUpdatesFinish() = runBlocking {
        withTimeout(TIMEOUT) {
            publishing.scheduler.kick()
            policy.keepRunning.first { it }

            publishing.release.send(Unit)
            policy.keepRunning.first { !it }
        }
        Unit
    }

    @Test
    fun aQuickUpdateDoesNotShowTheTray() = runBlocking {
        val seen = mutableListOf<Boolean>()
        val watching = policy.keepRunning.onEach(seen::add).launchIn(this)
        delay(SETTLED)

        publishing.scheduler.kick()
        publishing.release.send(Unit)
        delay(SETTLED)
        watching.cancel()

        assertEquals(listOf(false), seen)
    }

    @Test
    fun updatesThatFollowATransferKeepItRunning() = runBlocking {
        val seen = mutableListOf<Boolean>()
        transfers.value = 1
        val watching = policy.keepRunning.onEach(seen::add).launchIn(this)
        delay(QUICK)

        publishing.scheduler.kick()
        transfers.value = 0
        delay(SETTLED)
        watching.cancel()
        publishing.release.send(Unit)

        assertEquals(listOf(true), seen)
    }

    private companion object {
        val TIMEOUT = 15.seconds
        val SETTLED = 2500.milliseconds
        val QUICK = 300.milliseconds
    }
}
