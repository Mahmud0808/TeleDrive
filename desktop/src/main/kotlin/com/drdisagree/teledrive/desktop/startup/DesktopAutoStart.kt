package com.drdisagree.teledrive.desktop.startup

import com.drdisagree.teledrive.core.common.SafeLog
import com.sun.jna.Platform
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import java.io.File

class DesktopAutoStart {

    private val launcher: String? = System.getProperty(APP_PATH_PROPERTY)
        ?.takeIf { File(it).isFile }

    private val home = File(System.getProperty("user.home").orEmpty())

    fun apply(enabled: Boolean) {
        val path = launcher ?: return

        runCatching {
            when {
                Platform.isWindows() -> applyWindows(path, enabled)
                Platform.isMac() -> applyMac(path, enabled)
                else -> applyLinux(path, enabled)
            }
        }.onFailure { SafeLog.w(TAG, "Could not update start with computer", it) }
    }

    private fun applyWindows(path: String, enabled: Boolean) {
        val exists = Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, ENTRY_NAME)

        if (enabled) {
            Advapi32Util.registrySetStringValue(
                WinReg.HKEY_CURRENT_USER,
                RUN_KEY,
                ENTRY_NAME,
                "\"$path\" $BACKGROUND_ARG"
            )
        } else if (exists) {
            Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, ENTRY_NAME)
        }
    }

    private fun applyMac(path: String, enabled: Boolean) {
        val file = File(home, "Library/LaunchAgents/$MAC_LABEL.plist")
        if (!enabled) {
            file.delete()
            return
        }

        file.parentFile?.mkdirs()
        file.writeText(
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
            <plist version="1.0">
            <dict>
                <key>Label</key>
                <string>$MAC_LABEL</string>
                <key>ProgramArguments</key>
                <array>
                    <string>${xmlEscape(path)}</string>
                    <string>$BACKGROUND_ARG</string>
                </array>
                <key>RunAtLoad</key>
                <true/>
            </dict>
            </plist>
            """.trimIndent() + "\n"
        )
    }

    private fun applyLinux(path: String, enabled: Boolean) {
        val configHome = System.getenv("XDG_CONFIG_HOME")?.let(::File) ?: File(home, ".config")
        val file = File(configHome, "autostart/$LINUX_ENTRY")
        if (!enabled) {
            file.delete()
            return
        }

        file.parentFile?.mkdirs()
        file.writeText(
            """
            [Desktop Entry]
            Type=Application
            Name=TeleDrive
            Exec="${path.replace("\"", "\\\"")}" $BACKGROUND_ARG
            X-GNOME-Autostart-enabled=true
            """.trimIndent() + "\n"
        )
    }

    private fun xmlEscape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    companion object {
        const val BACKGROUND_ARG = "--background"
        private const val TAG = "DesktopAutoStart"
        private const val APP_PATH_PROPERTY = "jpackage.app-path"
        private const val RUN_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Run"
        private const val ENTRY_NAME = "TeleDrive"
        private const val MAC_LABEL = "com.drdisagree.teledrive"
        private const val LINUX_ENTRY = "teledrive.desktop"
    }
}
