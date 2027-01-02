package com.drdisagree.teledrive.core.files

import java.io.File
import java.io.IOException

object FileMimeTypes {

    private const val HEAD_BYTES = 16 * 1024

    fun of(file: File, name: String = file.name): String =
        if (isTypeScript(file, name)) MimeTypes.PLAIN_TEXT else MimeTypes.fromFileName(name)

    fun isTypeScript(file: File, name: String): Boolean {
        if (!TypeScriptNames.matches(name) || !file.isFile || OnlineOnlyFile.isOnlineOnly(file)) return false

        return readHead(file)?.let { !TransportStream.isPresentIn(it) } == true
    }

    private fun readHead(file: File): ByteArray? = try {
        file.inputStream().use { input ->
            val buffer = ByteArray(HEAD_BYTES)
            var filled = 0
            var read = input.read(buffer)

            while (read > 0) {
                filled += read
                read = input.read(buffer, filled, buffer.size - filled)
            }

            buffer.copyOf(filled)
        }
    } catch (_: IOException) {
        null
    }
}
