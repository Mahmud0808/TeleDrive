package com.drdisagree.teledrive.desktop.tray

import java.io.File

class TrayHint(private val directory: File) {

    fun claimFirstTime(): Boolean = runCatching {
        directory.mkdirs()
        File(directory, MARKER).createNewFile()
    }.getOrDefault(false)

    private companion object {
        const val MARKER = "tray-hint-shown"
    }
}
