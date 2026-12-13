package com.drdisagree.teledrive.desktop.network

import com.sun.jna.Platform

fun interface MeteredProbe {

    fun isMetered(): Boolean?

    companion object {
        fun forCurrentOs(): MeteredProbe? = when {
            Platform.isWindows() -> WindowsMeteredProbe()
            Platform.isLinux() -> LinuxMeteredProbe()
            else -> null
        }
    }
}
