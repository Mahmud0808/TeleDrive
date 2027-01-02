package com.drdisagree.teledrive.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseAssetSelectorTest {

    private val selector = ReleaseAssetSelector()
    private val validHash = "a".repeat(64)

    @Test
    fun `selects first matching android abi then falls back to universal`() {
        val release = release(
            asset("TeleDrive-1.8.2-armeabi-v7a-release.apk"),
            asset("TeleDrive-1.8.2-universal-release.apk")
        )

        val pickedAbi = selector.select(release, InstallTarget.Android(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals("TeleDrive-1.8.2-armeabi-v7a-release.apk", pickedAbi?.asset?.name)
        assertEquals("teledrive-update-1.8.2.apk", pickedAbi?.localFileName)

        val pickedFallback = selector.select(release, InstallTarget.Android(listOf("x86_64")))
        assertEquals("TeleDrive-1.8.2-universal-release.apk", pickedFallback?.asset?.name)
    }

    @Test
    fun `selects exact asset for each desktop target`() {
        val release = release(
            asset("TeleDrive-1.8.2.msi"),
            asset("TeleDrive-1.8.2.dmg"),
            asset("teledrive_1.8.2_amd64.deb"),
            asset("teledrive-1.8.2.x86_64.rpm"),
            asset("TeleDrive-1.8.2-x86_64.AppImage")
        )

        assertEquals("teledrive-update-1.8.2.msi", selector.select(release, InstallTarget.WindowsMsi)?.localFileName)
        assertEquals("teledrive-update-1.8.2.dmg", selector.select(release, InstallTarget.MacDmg)?.localFileName)
        assertEquals("teledrive-update-1.8.2.deb", selector.select(release, InstallTarget.LinuxDeb)?.localFileName)
        assertEquals("teledrive-update-1.8.2.rpm", selector.select(release, InstallTarget.LinuxRpm)?.localFileName)
        assertEquals(
            "teledrive-update-1.8.2.AppImage",
            selector.select(release, InstallTarget.LinuxAppImage("/home/u/TeleDrive.AppImage"))?.localFileName
        )
        assertNull(selector.select(release, InstallTarget.Unsupported))
    }

    @Test
    fun `returns null when asset is missing`() {
        val release = release(asset("TeleDrive-1.8.2.msi"))
        assertNull(selector.select(release, InstallTarget.MacDmg))
        assertNull(selector.select(release, InstallTarget.LinuxDeb))
    }

    @Test
    fun `rejects missing or malformed digest`() {
        assertNull(selector.select(release(asset("TeleDrive-1.8.2.msi", sha = null)), InstallTarget.WindowsMsi))
        assertNull(selector.select(release(asset("TeleDrive-1.8.2.msi", sha = "abc")), InstallTarget.WindowsMsi))
        assertNull(
            selector.select(
                release(asset("TeleDrive-1.8.2.msi", sha = "z".repeat(SHA256_LEN))),
                InstallTarget.WindowsMsi
            )
        )
    }

    @Test
    fun `rejects non-https wrong repo userinfo and non-positive size`() {
        val badUrls = listOf(
            "http://github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/TeleDrive-1.8.2.msi",
            "https://evil.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/TeleDrive-1.8.2.msi",
            "https://github.com/other/TeleDrive/releases/download/v1.8.2/TeleDrive-1.8.2.msi",
            "https://user:pass@github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/TeleDrive-1.8.2.msi",
            "https://github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/../evil.msi",
            "https://github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/%2e%2e/evil.msi",
            "https://github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/%5cevil.msi",
            "https://github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/sub\\evil.msi"
        )
        for (url in badUrls) {
            assertNull(
                "Expected rejection for $url",
                selector.select(release(asset("TeleDrive-1.8.2.msi", url = url)), InstallTarget.WindowsMsi)
            )
        }
        assertNull(selector.select(release(asset("TeleDrive-1.8.2.msi", size = 0)), InstallTarget.WindowsMsi))
        assertNull(selector.select(release(asset("TeleDrive-1.8.2.msi", size = -5)), InstallTarget.WindowsMsi))
    }

    @Test
    fun `safePageUrl rejects traversal encoded dots backslashes and bad hosts`() {
        val valid = "https://github.com/Mahmud0808/TeleDrive/releases/tag/v1.8.2"
        assertEquals(valid, UpdateValidation.safePageUrl(valid))
        val bad = listOf(
            "http://github.com/Mahmud0808/TeleDrive/releases/tag/v1.8.2",
            "https://evil.example/Mahmud0808/TeleDrive/releases/tag/v1.8.2",
            "https://github.com/other/TeleDrive/releases/tag/v1.8.2",
            "https://github.com/Mahmud0808/TeleDrive/releases/%2e%2e/evil",
            "https://github.com/Mahmud0808/TeleDrive/releases/../evil",
            "https://github.com/Mahmud0808/TeleDrive/releases/%5cevil",
            "https://github.com/Mahmud0808/TeleDrive/releases/a\\b"
        )
        for (url in bad) {
            assertEquals("Expected fallback for $url", AppLinks.RELEASES, UpdateValidation.safePageUrl(url))
        }
    }

    @Test
    fun `rejects unsafe asset names and versions`() {
        assertNull(
            selector.select(
                AppRelease(
                    version = "1.8.2/..",
                    notes = "",
                    pageUrl = "https://github.com/Mahmud0808/TeleDrive/releases/tag/v1.8.2",
                    assets = listOf(asset("TeleDrive-1.8.2.msi"))
                ),
                InstallTarget.WindowsMsi
            )
        )
        assertNull(
            selector.select(
                release(asset("../TeleDrive-1.8.2.msi")),
                InstallTarget.WindowsMsi
            )
        )
    }

    private fun release(vararg assets: ReleaseAsset) = AppRelease(
        version = "1.8.2",
        notes = "notes",
        pageUrl = "https://github.com/Mahmud0808/TeleDrive/releases/tag/v1.8.2",
        assets = assets.toList()
    )

    private fun asset(
        name: String,
        size: Long = 1024L,
        sha: String? = validHash,
        url: String = "https://github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/$name"
    ) = ReleaseAsset(name = name, downloadUrl = url, sizeBytes = size, sha256 = sha)

    private companion object {
        const val SHA256_LEN = 64
    }
}
