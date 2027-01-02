package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.core.crypto.DriveAccessRegistry

internal suspend fun TelegramClient.resolveStorageChat(storedChatId: Long?, access: DriveAccessRegistry): Long =
    storedChatId?.takeIf { access.isGuest(it) } ?: ensureStorageChat(storedChatId)
