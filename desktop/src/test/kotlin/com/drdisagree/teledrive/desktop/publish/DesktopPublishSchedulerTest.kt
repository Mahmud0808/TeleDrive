package com.drdisagree.teledrive.desktop.publish

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopPublishSchedulerTest {

    private val publishing = GatedPublishing()
    private val scheduler = publishing.scheduler

    @After
    fun tearDown() = publishing.close()

    @Test
    fun reportsPublishingUntilTheRunEnds() = runBlocking {
        assertFalse(scheduler.publishing.value)

        scheduler.kick()
        assertTrue(scheduler.publishing.value)

        publishing.release.send(Unit)
        withTimeout(TIMEOUT) { scheduler.publishing.first { !it } }
        Unit
    }

    @Test
    fun aChangeMadeDuringARunGetsItsOwnRun() = runBlocking {
        withTimeout(TIMEOUT) {
            scheduler.kick()
            publishing.started.receive()

            scheduler.kick()
            publishing.release.send(Unit)
            publishing.started.receive()
            assertTrue(scheduler.publishing.value)

            publishing.release.send(Unit)
            scheduler.publishing.first { !it }
        }
        Unit
    }

    private companion object {
        val TIMEOUT = 10.seconds
    }
}
