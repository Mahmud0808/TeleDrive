package com.drdisagree.teledrive.desktop.tray

import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.desktop.publish.GatedPublishing
import com.drdisagree.teledrive.desktop.publish.unused
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
    private val policy = policy(UserPreferences())

    @After
    fun tearDown() = publishing.close()

    @Test
    fun staysRunningUntilCaptionUpdatesFinish() = runBlocking {
        withTimeout(TIMEOUT) {
            publishing.scheduler.kick()
            policy.reason.first { it == BackgroundReason.CAPTION_UPDATES }

            publishing.release.send(Unit)
            policy.reason.first { it == BackgroundReason.NONE }
        }
        Unit
    }

    @Test
    fun aQuickUpdateDoesNotShowTheTray() = runBlocking {
        val seen = mutableListOf<BackgroundReason>()
        val watching = policy.reason.onEach(seen::add).launchIn(this)
        delay(SETTLED)

        publishing.scheduler.kick()
        publishing.release.send(Unit)
        delay(SETTLED)
        watching.cancel()

        assertEquals(listOf(BackgroundReason.NONE), seen)
    }

    @Test
    fun updatesThatFollowATransferKeepItRunning() = runBlocking {
        val seen = mutableListOf<BackgroundReason>()
        transfers.value = 1
        val watching = policy.reason.onEach(seen::add).launchIn(this)
        delay(QUICK)

        publishing.scheduler.kick()
        transfers.value = 0
        delay(SETTLED)
        watching.cancel()
        publishing.release.send(Unit)

        assertEquals(listOf(BackgroundReason.TRANSFERS, BackgroundReason.CAPTION_UPDATES), seen)
    }

    @Test
    fun autoBackupIsTheReasonEvenDuringATransfer() = runBlocking {
        transfers.value = 1
        val backingUp = policy(UserPreferences(onboardingComplete = true, autoBackupEnabled = true))

        assertEquals(BackgroundReason.BACKUP, withTimeout(TIMEOUT) { backingUp.reason.first() })
    }

    private fun policy(preferences: UserPreferences) = DesktopBackgroundPolicy(
        settingsRepository = object : SettingsRepository by unused() {
            override val preferences: Flow<UserPreferences> = flowOf(preferences)
        },
        transferRepository = object : TransferRepository by unused() {
            override fun observeActiveCount(chatId: Long?): Flow<Int> = transfers
        },
        publishScheduler = publishing.scheduler,
        streamServer = LocalStreamServer()
    )

    private companion object {
        val TIMEOUT = 15.seconds
        val SETTLED = 2500.milliseconds
        val QUICK = 300.milliseconds
    }
}
