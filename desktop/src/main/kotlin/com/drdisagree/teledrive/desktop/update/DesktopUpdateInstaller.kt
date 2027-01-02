package com.drdisagree.teledrive.desktop.update

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.update.InstallTarget
import com.drdisagree.teledrive.core.update.UpdateInstaller
import java.io.File
import java.util.concurrent.TimeUnit

class DesktopUpdateInstaller(
    private val detector: DesktopInstallDetector,
    private val quitSignal: UpdateQuitSignal
) : UpdateInstaller {

    override val quitsOnInstall: Boolean = true

    override fun detectTarget(): InstallTarget = detector.detect()

    override fun install(filePath: String, target: InstallTarget): Result<Unit> = runCatching {
        when (target) {
            InstallTarget.WindowsMsi -> {
                val systemRoot = System.getenv("SystemRoot")?.takeIf { it.isNotBlank() } ?: "C:\\Windows"
                val msiexec = File(systemRoot, "System32\\msiexec.exe").absolutePath
                launchAndVerify(listOf(msiexec, "/i", filePath), waitMs = QUICK_EXIT_WAIT_MS)
            }

            InstallTarget.MacDmg -> {
                launchAndVerify(
                    listOf("/usr/bin/open", filePath),
                    waitMs = OPEN_DMG_WAIT_MS,
                    requireExit = true
                )
            }

            InstallTarget.LinuxDeb,
            InstallTarget.LinuxRpm -> {
                launchAndVerify(listOf("xdg-open", filePath), waitMs = XDG_OPEN_WAIT_MS)
            }

            is InstallTarget.LinuxAppImage -> {
                AppImageReplacer.replace(File(filePath), File(target.currentPath)).getOrThrow()
            }

            is InstallTarget.Android,
            InstallTarget.Unsupported -> error("Unsupported desktop install target")
        }
    }.onFailure {
        SafeLog.w(TAG, "Desktop update install failed for ${target::class.simpleName}")
    }.onSuccess {
        quitSignal.requestQuit()
    }

    private fun launchAndVerify(
        command: List<String>,
        waitMs: Long,
        requireExit: Boolean = false
    ) {
        val process = ProcessBuilder(command)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        val finished = process.waitFor(waitMs, TimeUnit.MILLISECONDS)
        if (finished && process.exitValue() != 0) {
            error("Installer exited with code ${process.exitValue()}")
        }
        if (requireExit && !finished) {
            error("Installer command timed out")
        }
    }

    private companion object {
        const val TAG = "DesktopUpdateInstaller"
        const val QUICK_EXIT_WAIT_MS = 500L
        const val XDG_OPEN_WAIT_MS = 3_000L
        const val OPEN_DMG_WAIT_MS = 10_000L
    }
}
