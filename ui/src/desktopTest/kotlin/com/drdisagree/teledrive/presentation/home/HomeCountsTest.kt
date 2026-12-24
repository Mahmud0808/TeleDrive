package com.drdisagree.teledrive.presentation.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeCountsTest {

    @Test
    fun `files in a missing folder are left out of the not backed up count`() {
        assertEquals(2, counts(total = 10, backedUp = 7, unavailable = 1).notBackedUp)
        assertEquals(0, counts(total = 10, backedUp = 9, unavailable = 1).notBackedUp)
        assertEquals(0, counts(total = 10, backedUp = 10, unavailable = 1).notBackedUp)
    }

    private fun counts(total: Int, backedUp: Int, unavailable: Int) = HomeCounts(
        total = total,
        remoteBytes = 0,
        backedUp = backedUp,
        pending = 0,
        failed = 0,
        unavailable = unavailable
    )
}
