package com.drdisagree.teledrive.desktop.update

import com.drdisagree.teledrive.core.update.InstallTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopInstallDetectorTest {

    @Test
    fun `returns unsupported when not launched from jpackage`() {
        val detector = DesktopInstallDetector(osName = "Mac OS X", osArch = "aarch64", appPath = null)
        assertEquals(InstallTarget.Unsupported, detector.detect())
    }

    @Test
    fun `returns unsupported for ci package`() {
        val detector = DesktopInstallDetector(
            osName = "Windows 11",
            osArch = "amd64",
            appPath = """C:\Users\u\AppData\Local\TeleDrive CI\TeleDrive CI.exe"""
        )
        assertEquals(InstallTarget.Unsupported, detector.detect())
    }

    @Test
    fun `detects windows msi and mac arm64 dmg only`() {
        assertEquals(
            InstallTarget.WindowsMsi,
            DesktopInstallDetector(
                osName = "Windows 11",
                osArch = "amd64",
                appPath = """C:\Users\u\AppData\Local\TeleDrive\TeleDrive.exe"""
            ).detect()
        )
        assertEquals(
            InstallTarget.MacDmg,
            DesktopInstallDetector(
                osName = "Mac OS X",
                osArch = "aarch64",
                appPath = "/Applications/TeleDrive.app/Contents/MacOS/TeleDrive"
            ).detect()
        )
        assertEquals(
            InstallTarget.Unsupported,
            DesktopInstallDetector(
                osName = "Mac OS X",
                osArch = "x86_64",
                appPath = "/Applications/TeleDrive.app/Contents/MacOS/TeleDrive"
            ).detect()
        )
    }

    @Test
    fun `detects linux appimage when env and appDir match`() {
        val env = mapOf(
            "APPIMAGE" to "/home/u/Applications/TeleDrive.AppImage",
            "APPDIR" to "/tmp/.mount_TeleDr"
        )
        val detector = DesktopInstallDetector(
            osName = "Linux",
            osArch = "amd64",
            appPath = "/tmp/.mount_TeleDr/bin/TeleDrive",
            env = env::get,
            isRegularFile = { it == "/home/u/Applications/TeleDrive.AppImage" }
        )
        assertEquals(
            InstallTarget.LinuxAppImage("/home/u/Applications/TeleDrive.AppImage"),
            detector.detect()
        )

        val missingAppDir = DesktopInstallDetector(
            osName = "Linux",
            osArch = "amd64",
            appPath = "/tmp/.mount_TeleDr/bin/TeleDrive",
            env = mapOf("APPIMAGE" to "/home/u/Applications/TeleDrive.AppImage")::get,
            isRegularFile = { true }
        )
        assertEquals(InstallTarget.Unsupported, missingAppDir.detect())
    }

    @Test
    fun `detects linux deb and rpm only when unambiguous`() {
        val debOnly = linuxOptDetector { cmd ->
            if (cmd.first() == "dpkg-query") {
                DesktopInstallDetector.CommandOutput(0, "install ok installed\n")
            } else {
                DesktopInstallDetector.CommandOutput(1, "")
            }
        }
        assertEquals(InstallTarget.LinuxDeb, debOnly.detect())

        val rpmOnly = linuxOptDetector { cmd ->
            if (cmd.first() == "rpm") {
                DesktopInstallDetector.CommandOutput(0, "teledrive-1.8.1-1.x86_64\n")
            } else {
                DesktopInstallDetector.CommandOutput(1, "")
            }
        }
        assertEquals(InstallTarget.LinuxRpm, rpmOnly.detect())

        val both = linuxOptDetector {
            DesktopInstallDetector.CommandOutput(0, "install ok installed")
        }
        assertEquals(InstallTarget.Unsupported, both.detect())

        val neither = linuxOptDetector {
            DesktopInstallDetector.CommandOutput(1, "")
        }
        assertEquals(InstallTarget.Unsupported, neither.detect())
    }

    private fun linuxOptDetector(
        runner: (List<String>) -> DesktopInstallDetector.CommandOutput
    ) = DesktopInstallDetector(
        osName = "Linux",
        osArch = "x86_64",
        appPath = "/opt/teledrive/bin/TeleDrive",
        env = { null },
        commandRunner = runner
    )
}
