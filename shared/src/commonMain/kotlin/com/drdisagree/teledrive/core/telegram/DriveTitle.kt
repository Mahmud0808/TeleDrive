package com.drdisagree.teledrive.core.telegram

object DriveTitle {

    const val PREFIX = "TeleDrive"
    private const val MAX_LABEL_LENGTH = 48

    fun of(label: String): String {
        val trimmed = label.trim()
            .removePrefix(PREFIX)
            .trim()
            .take(MAX_LABEL_LENGTH)

        return if (trimmed.isEmpty()) PREFIX else "$PREFIX $trimmed"
    }

    fun matches(title: String): Boolean = title == PREFIX || title.startsWith("$PREFIX ")
}
