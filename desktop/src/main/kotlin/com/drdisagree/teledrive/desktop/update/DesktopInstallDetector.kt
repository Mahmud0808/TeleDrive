package com.drdisagree.teledrive.desktop.update

import com.drdisagree.teledrive.core.update.InstallTarget
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class DesktopInstallDetector(
    private val osName: String = System.getProperty("os.name").orEmpty(),
    private val osArch: String = System.getProperty("os.arch").orEmpty(),
    private val appPath: String? = System.getProperty("jpackage.app-path"),
    private val env: (String) -> String? = System::getenv,
    private val isRegularFile: (String) -> Boolean = { File(it).isFile },
    private val commandRunner: (List<String>) -> CommandOutput = ::runCommand
) {

    data class CommandOutput(val exitCode: Int, val stdout: String)

    fun detect(): InstallTarget {
        val path = appPath?.takeIf { it.isNotBlank() && !isCiPackage(it) }
            ?: return InstallTarget.Unsupported
        val os = osName.lowercase()
        val arch = osArch.lowercase()

        return when {
            os.contains("win") -> InstallTarget.WindowsMsi
            os.contains("mac") -> if (arch in ARM64_ARCHES) {
                InstallTarget.MacDmg
            } else {
                InstallTarget.Unsupported
            }
            os.contains("linux") -> detectLinux(path, arch)
            else -> InstallTarget.Unsupported
        }
    }

    private fun detectLinux(path: String, arch: String): InstallTarget {
        val appImage = env("APPIMAGE")?.takeIf { it.isNotBlank() }
        val appDir = env("APPDIR")?.takeIf { it.isNotBlank() }

        return when {
            arch !in X64_ARCHES -> InstallTarget.Unsupported
            appImage != null -> if (appDir != null && isInsideDir(path, appDir) && isRegularFile(appImage)) {
                InstallTarget.LinuxAppImage(appImage)
            } else {
                InstallTarget.Unsupported
            }
            isInsideDir(path, OPT_INSTALL_DIR) -> detectLinuxPackage()
            else -> InstallTarget.Unsupported
        }
    }

    private fun detectLinuxPackage(): InstallTarget {
        val debInstalled = runCatching {
            val out = commandRunner(listOf("dpkg-query", "-W", "-f=\${Status}", LINUX_PACKAGE))
            out.exitCode == 0 && out.stdout.trim() == "install ok installed"
        }.getOrDefault(false)

        val rpmInstalled = runCatching {
            val out = commandRunner(listOf("rpm", "-q", LINUX_PACKAGE))
            out.exitCode == 0
        }.getOrDefault(false)

        return when {
            debInstalled && !rpmInstalled -> InstallTarget.LinuxDeb
            rpmInstalled && !debInstalled -> InstallTarget.LinuxRpm
            else -> InstallTarget.Unsupported
        }
    }

    private fun isInsideDir(path: String, dir: String): Boolean {
        val normalizedDir = dir.trimEnd('/', '\\')
        return path == normalizedDir ||
            path.startsWith("$normalizedDir/") ||
            path.startsWith("$normalizedDir\\")
    }

    private fun isCiPackage(path: String): Boolean {
        val lower = path.lowercase()
        return lower.contains("teledrive ci") || lower.contains("teledrive-ci")
    }

    companion object {
        private const val LINUX_PACKAGE = "teledrive"
        private const val OPT_INSTALL_DIR = "/opt/teledrive"
        private const val COMMAND_TIMEOUT_SECONDS = 5L
        private val ARM64_ARCHES = setOf("aarch64", "arm64")
        private val X64_ARCHES = setOf("amd64", "x86_64")

        private fun runCommand(command: List<String>): CommandOutput {
            val process = ProcessBuilder(command)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start()
            val out = StringBuilder()
            val reader = thread(isDaemon = true) {
                runCatching {
                    process.inputStream.bufferedReader().use { out.append(it.readText()) }
                }
            }
            val finished = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                reader.join(TimeUnit.SECONDS.toMillis(1))
                return CommandOutput(-1, "")
            }
            reader.join(TimeUnit.SECONDS.toMillis(1))
            return CommandOutput(process.exitValue(), out.toString())
        }
    }
}
