package com.drdisagree.teledrive.desktop.network

import com.sun.jna.Platform
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test

class WindowsMeteredProbeTest {

    @Test
    fun `the probe reads the connection cost`() {
        assumeTrue(Platform.isWindows())
        assertNotNull(WindowsMeteredProbe().isMetered())
    }
}
