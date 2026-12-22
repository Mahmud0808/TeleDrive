package com.drdisagree.teledrive.desktop.power

import com.drdisagree.teledrive.presentation.platform.PowerSaveMonitor
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.time.Duration.Companion.seconds

class DesktopPowerSaveMonitor : PowerSaveMonitor {

    private val os = System.getProperty("os.name").orEmpty().lowercase()

    override val powerSaving: Flow<Boolean> = flow {
        while (true) {
            emit(runCatching { check() }.getOrDefault(false))
            delay(POLL_INTERVAL)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    private fun check(): Boolean = when {
        os.contains("win") -> windowsSaving()
        os.contains("mac") -> macSaving()
        else -> linuxSaving()
    }

    private fun windowsSaving(): Boolean {
        val status = SystemPowerStatus()
        if (!Kernel32Battery.INSTANCE.GetSystemPowerStatus(status)) return false
        return status.systemStatusFlag.toInt() == 1
    }

    private fun macSaving(): Boolean =
        run("pmset", "-g")?.lineSequence()?.any { MAC_LOW_POWER.matches(it.trim()) } == true

    private fun linuxSaving(): Boolean {
        val profile = File(PLATFORM_PROFILE)
        if (profile.canRead() && profile.readText().trim() == "low-power") return true
        return run("powerprofilesctl", "get")?.trim() == "power-saver"
    }

    private fun run(vararg command: String): String? {
        val process = ProcessBuilder(*command).redirectErrorStream(true).start()
        if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            return null
        }

        val output = process.inputStream.bufferedReader().use { it.readText() }
        return output.takeIf { process.exitValue() == 0 }
    }

    private companion object {
        val POLL_INTERVAL = 30.seconds
        const val COMMAND_TIMEOUT_SECONDS = 3L
        const val PLATFORM_PROFILE = "/sys/firmware/acpi/platform_profile"
        val MAC_LOW_POWER = Regex("""(lowpowermode|powermode)\s+1""")
    }
}
