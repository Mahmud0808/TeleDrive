package com.drdisagree.teledrive.desktop.window

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sun.jna.Native
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinUser
import java.awt.Window

class WindowsFullscreen(private val window: Window) {

    var isActive by mutableStateOf(false)
        private set

    private var savedStyle = 0
    private var savedBounds = WinDef.RECT()

    fun toggle() {
        if (isActive) exit() else enter()
    }

    private fun enter() {
        val hwnd = hwnd() ?: return
        val user32 = User32.INSTANCE
        val bounds = WinDef.RECT()
        if (!user32.GetWindowRect(hwnd, bounds)) return

        val monitor = WinUser.MONITORINFO()
        val handle = user32.MonitorFromWindow(hwnd, WinUser.MONITOR_DEFAULTTONEAREST)
        if (!user32.GetMonitorInfo(handle, monitor).booleanValue()) return

        savedStyle = user32.GetWindowLong(hwnd, WinUser.GWL_STYLE)
        savedBounds = bounds
        user32.SetWindowLong(hwnd, WinUser.GWL_STYLE, savedStyle and FRAME_STYLES.inv())
        place(hwnd, monitor.rcMonitor)
        isActive = true
    }

    private fun exit() {
        isActive = false
        val hwnd = hwnd() ?: return
        User32.INSTANCE.SetWindowLong(hwnd, WinUser.GWL_STYLE, savedStyle)
        place(hwnd, savedBounds)
    }

    private fun place(hwnd: WinDef.HWND, rect: WinDef.RECT) {
        User32.INSTANCE.SetWindowPos(
            hwnd,
            null,
            rect.left,
            rect.top,
            rect.right - rect.left,
            rect.bottom - rect.top,
            PLACE_FLAGS
        )
    }

    private fun hwnd(): WinDef.HWND? =
        Native.getComponentPointer(window)?.let { WinDef.HWND(it) }

    private companion object {
        const val WS_CAPTION = 0x00C00000
        const val WS_THICKFRAME = 0x00040000
        const val FRAME_STYLES = WS_CAPTION or WS_THICKFRAME
        const val SWP_NOZORDER = 0x0004
        const val SWP_FRAMECHANGED = 0x0020
        const val SWP_NOOWNERZORDER = 0x0200
        const val PLACE_FLAGS = SWP_NOZORDER or SWP_FRAMECHANGED or SWP_NOOWNERZORDER
    }
}
