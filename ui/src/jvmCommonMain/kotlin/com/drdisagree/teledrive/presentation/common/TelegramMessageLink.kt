package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.domain.model.DriveFile

data class TelegramMessageLink(private val channelId: Long, private val postId: Long) {

    val appUrl: String get() = "tg://privatepost?channel=$channelId&post=$postId"

    val webUrl: String get() = "https://t.me/c/$channelId/$postId"

    companion object {
        private const val CHANNEL_ID_OFFSET = 1_000_000_000_000L
        private const val MESSAGE_ID_STEP = 1L shl 20

        fun of(file: DriveFile): TelegramMessageLink? {
            val channelId = -(file.chatId ?: 0) - CHANNEL_ID_OFFSET
            val messageId = file.messageId ?: 0
            val sent = messageId > 0 && messageId % MESSAGE_ID_STEP == 0L

            return if (channelId > 0 && sent) {
                TelegramMessageLink(channelId, messageId / MESSAGE_ID_STEP)
            } else {
                null
            }
        }
    }
}
