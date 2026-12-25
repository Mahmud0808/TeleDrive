package com.drdisagree.teledrive.desktop.tray

import com.drdisagree.teledrive.core.common.SafeLog
import java.awt.SystemTray
import java.awt.TrayIcon
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

class TrayPresenter(private val retryDelay: Duration = 3.seconds) {

    private var icon: TrayIcon? = null

    val canReopenWindow: Boolean
        get() = icon != null && SystemTray.isSupported()

    suspend fun show(attach: () -> TrayIcon) {
        repeat(MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) delay(retryDelay)

            icon = runCatching(attach)
                .onFailure { SafeLog.w(TAG, "Tray icon could not be shown", it) }
                .getOrNull()

            if (icon != null) return
        }
    }

    fun update(change: (TrayIcon) -> Unit) {
        icon?.let(change)
    }

    fun notify(title: String, message: String) {
        icon?.displayMessage(title, message, TrayIcon.MessageType.NONE)
    }

    fun hide() {
        icon?.let { shown -> runCatching { SystemTray.getSystemTray().remove(shown) } }
        icon = null
    }

    private companion object {
        const val TAG = "Tray"
        const val MAX_ATTEMPTS = 5
    }
}
