package com.drdisagree.teledrive.domain.model

import com.drdisagree.teledrive.core.network.NetworkStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoDownloadTest {

    private val mb = 1024L * 1024

    @Test
    fun `the default keeps the old ten megabyte limit on any network`() {
        val prefs = UserPreferences()

        assertTrue(AutoDownload.allows(prefs, 10 * mb, NetworkStatus.METERED))
        assertFalse(AutoDownload.allows(prefs, 10 * mb + 1, NetworkStatus.UNMETERED))
    }

    @Test
    fun `off blocks everything and no limit allows any size`() {
        assertFalse(
            AutoDownload.allows(
                UserPreferences(autoDownloadLimitMb = AutoDownload.OFF),
                1,
                NetworkStatus.UNMETERED
            )
        )

        assertTrue(
            AutoDownload.allows(
                UserPreferences(autoDownloadLimitMb = AutoDownload.NO_LIMIT),
                50_000 * mb,
                NetworkStatus.UNMETERED
            )
        )
    }

    @Test
    fun `wifi only waits for an unmetered network`() {
        val prefs = UserPreferences(autoDownloadWifiOnly = true)

        assertFalse(AutoDownload.allows(prefs, mb, NetworkStatus.METERED))
        assertFalse(AutoDownload.allows(prefs, mb, NetworkStatus.UNAVAILABLE))
        assertTrue(AutoDownload.allows(prefs, mb, NetworkStatus.UNMETERED))
    }
}
