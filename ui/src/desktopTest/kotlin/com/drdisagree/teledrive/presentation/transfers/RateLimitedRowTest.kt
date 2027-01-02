package com.drdisagree.teledrive.presentation.transfers

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.presentation.transfers.components.TransferRow
import java.util.Locale
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class RateLimitedRowTest {

    @get:Rule
    val rule = createComposeRule()

    private val locale = Locale.getDefault()

    @Before
    fun setUp() = Locale.setDefault(Locale.ENGLISH)

    @After
    fun tearDown() = Locale.setDefault(locale)

    @Test
    fun `a waiting transfer names the limit instead of an old speed`() {
        show(TransferState.RUNNING, waitEnd())

        expect(NOTICE, 1)
        expect(SPEED_UNIT, 0)
    }

    @Test
    fun `a moving transfer shows its speed and no limit`() {
        show(TransferState.RUNNING, null)

        expect(NOTICE, 0)
        expect(SPEED_UNIT, 1)
    }

    @Test
    fun `a transfer paused during the wait does not promise to continue`() {
        show(TransferState.PAUSED, waitEnd())

        expect(NOTICE, 0)
    }

    @Test
    fun `a transfer stopped by the limit says how many seconds to wait`() {
        show(TransferState.FAILED, null, error = "Too Many Requests: retry after 12")

        expect("Try again in 12s", 1)
        expect("retry after", 0)
    }

    @Test
    fun `any other error is shown as it is`() {
        show(TransferState.FAILED, null, error = "No local copy")

        expect("No local copy", 1)
    }

    private fun waitEnd(): ComparableTimeMark = TimeSource.Monotonic.markNow() + WAIT_MINUTES.minutes

    private fun expect(text: String, count: Int) {
        rule.onAllNodesWithText(text, substring = true, useUnmergedTree = true)
            .assertCountEquals(count)
    }

    private fun show(
        state: TransferState,
        resumesAt: ComparableTimeMark?,
        error: String? = null
    ) {
        rule.mainClock.autoAdvance = false

        rule.setContent { TransferRow(transfer = transfer(state, error), resumesAt = resumesAt) }

        rule.mainClock.advanceTimeByFrame()
    }

    private fun transfer(state: TransferState, error: String?) = TransferTask(
        id = "id",
        type = TransferType.UPLOAD,
        fileId = null,
        displayName = "movie.bin",
        sizeBytes = SIZE,
        transferredBytes = SIZE / 2,
        state = state,
        priority = 0,
        errorMessage = error,
        speedBytesPerSecond = SPEED,
        createdAt = 1,
        updatedAt = 1,
        completedAt = null
    )

    private companion object {
        const val NOTICE = "Paused by Telegram's limit"
        const val SPEED_UNIT = "/s"
        const val WAIT_MINUTES = 5
        const val SIZE = 400_000_000L
        const val SPEED = 1_000_000L
    }
}
