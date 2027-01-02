package com.drdisagree.teledrive.core.files

import java.io.File
import java.io.IOException
import java.nio.file.Files

object OnlineOnlyFile {

    private const val ATTRIBUTE_OFFLINE = 0x1000
    private const val ATTRIBUTE_RECALL_ON_OPEN = 0x40000
    private const val ATTRIBUTE_RECALL_ON_DATA_ACCESS = 0x400000

    private const val ONLINE_ONLY =
        ATTRIBUTE_OFFLINE or ATTRIBUTE_RECALL_ON_OPEN or ATTRIBUTE_RECALL_ON_DATA_ACCESS

    fun isUnreadable(file: File): Boolean {
        val attributes = windowsAttributes(file) ?: return false

        return isOnlineOnly(attributes) && !canReadContent(file)
    }

    fun isOnlineOnly(file: File): Boolean = windowsAttributes(file)?.let(::isOnlineOnly) == true

    fun isOnlineOnly(attributes: Int): Boolean = attributes and ONLINE_ONLY != 0

    private fun windowsAttributes(file: File): Int? = runCatching {
        Files.getAttribute(file.toPath(), "dos:attributes") as? Int
    }.getOrNull()

    private fun canReadContent(file: File): Boolean = try {
        file.inputStream().use { it.read() }
        true
    } catch (_: IOException) {
        false
    }
}
