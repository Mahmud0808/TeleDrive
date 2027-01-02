package com.drdisagree.teledrive.core.telegram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveTitleTest {

    @Test
    fun `a renamed channel gets the prefix back`() {
        assertFalse(DriveTitle.matches("Holiday"))
        assertEquals("TeleDrive Holiday", DriveTitle.of("Holiday"))
        assertTrue(DriveTitle.matches(DriveTitle.of("Holiday")))
    }

    @Test
    fun `a drive title stays as it is`() {
        assertTrue(DriveTitle.matches("TeleDrive"))
        assertTrue(DriveTitle.matches("TeleDrive Work"))
        assertEquals("TeleDrive Work", DriveTitle.of("TeleDrive Work"))
        assertEquals("TeleDrive", DriveTitle.of("  "))
    }

    @Test
    fun `a title that only starts alike is not a drive`() {
        assertFalse(DriveTitle.matches("TeleDriveFans"))
    }
}
