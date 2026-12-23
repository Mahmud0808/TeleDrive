package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.domain.model.DriveChannel

class DriveLabels(
    private val channelDao: StorageChannelDao
) {

    suspend fun titled(title: String, chatId: Long?): String =
        labelOf(chatId)?.let { "$title · $it" } ?: title

    private suspend fun labelOf(chatId: Long?): String? {
        val channels = channelDao.all()
        if (channels.size < 2) return null

        return channels.firstOrNull { it.chatId == chatId }
            ?.let { DriveChannel.displayNameOf(it.title) }
    }
}
