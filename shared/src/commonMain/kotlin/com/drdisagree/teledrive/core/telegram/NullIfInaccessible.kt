package com.drdisagree.teledrive.core.telegram

inline fun <T> nullIfInaccessible(block: () -> T?): T? =
    try {
        block()
    } catch (e: TelegramException) {
        if (!e.meansInaccessible) throw e
        null
    }
