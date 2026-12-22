package com.drdisagree.teledrive.presentation.common

import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DayBucketTest {

    private val original = TimeZone.getDefault()

    @Before
    fun setUp() = TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"))

    @After
    fun tearDown() = TimeZone.setDefault(original)

    @Test
    fun `days are counted across a clock change`() {
        val now = at(2026, 3, 30, 12)

        assertEquals(DayBucket.Today, Formatters.dayBucket(Formatters.dayStart(at(2026, 3, 30, 1)), now))
        assertEquals(DayBucket.Yesterday, Formatters.dayBucket(Formatters.dayStart(at(2026, 3, 29, 12)), now))
        assertEquals(DayBucket.DaysAgo(2), Formatters.dayBucket(Formatters.dayStart(at(2026, 3, 28, 12)), now))
    }

    @Test
    fun `future days show their date`() {
        val tomorrow = Formatters.dayStart(at(2026, 3, 31, 12))

        assertEquals(DayBucket.Absolute(Formatters.date(tomorrow)), Formatters.dayBucket(tomorrow, at(2026, 3, 30, 12)))
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int): Long =
        LocalDateTime.of(year, month, day, hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
