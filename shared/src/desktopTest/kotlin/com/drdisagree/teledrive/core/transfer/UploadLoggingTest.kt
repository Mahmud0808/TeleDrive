package com.drdisagree.teledrive.core.transfer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UploadLoggingTest {

    @Test
    fun `progress that starts over is reported once`() {
        val log = UploadProgressLog(lastBytes = SENT, sizeBytes = SIZE)

        assertTrue(log.report(0))
        assertFalse(log.report(MB))
    }

    @Test
    fun `progress that resumes slightly behind is not reported`() {
        val log = UploadProgressLog(lastBytes = SENT, sizeBytes = SIZE)

        assertFalse(log.report(SENT - MB))
        assertFalse(log.report(SENT + MB))
    }

    @Test
    fun `a reason that may hold a path or a name is hidden`() {
        assertEquals("FILE_PARTS_INVALID", loggableReason("FILE_PARTS_INVALID"))
        assertEquals("details hidden", loggableReason("Can't open /storage/emulated/0/a.jpg"))
        assertEquals("details hidden", loggableReason("""File "a.jpg" was modified"""))
        assertEquals("details hidden", loggableReason("""C:\Users\me\a.jpg is missing"""))
    }

    private companion object {
        const val MB = 1024L * 1024
        const val SENT = 20 * MB
        const val SIZE = 100 * MB
    }
}
