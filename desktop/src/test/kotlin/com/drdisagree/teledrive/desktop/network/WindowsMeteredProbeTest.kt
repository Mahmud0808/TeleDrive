package com.drdisagree.teledrive.desktop.network

import com.sun.jna.Platform
import org.junit.Assume.assumeTrue
import org.junit.Test

class WindowsMeteredProbeTest {

    @Test
    fun `the probe runs without crashing`() {
        assumeTrue(Platform.isWindows())
        WindowsMeteredProbe().isMetered()
    }
}
