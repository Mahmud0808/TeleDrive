package com.drdisagree.teledrive.desktop.network

import java.util.concurrent.TimeUnit

class LinuxMeteredProbe : MeteredProbe {

    override fun isMetered(): Boolean? {
        val process = runCatching {
            ProcessBuilder(
                "busctl", "get-property",
                "org.freedesktop.NetworkManager",
                "/org/freedesktop/NetworkManager",
                "org.freedesktop.NetworkManager",
                "Metered"
            ).redirectErrorStream(true).start()
        }.getOrNull() ?: return null

        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroy()
            return null
        }

        if (process.exitValue() != 0) return null

        val value = process.inputStream.bufferedReader().use { it.readText() }
            .trim().substringAfterLast(' ').toIntOrNull() ?: return null
        return value == METERED_YES || value == METERED_GUESS_YES
    }

    private companion object {
        const val TIMEOUT_SECONDS = 3L
        const val METERED_YES = 1
        const val METERED_GUESS_YES = 3
    }
}
