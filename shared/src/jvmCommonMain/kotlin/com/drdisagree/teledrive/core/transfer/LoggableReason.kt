package com.drdisagree.teledrive.core.transfer

private val privateMarks = charArrayOf('/', '\\', '"')

internal fun loggableReason(message: String): String =
    if (message.indexOfAny(privateMarks) >= 0) "details hidden" else message
