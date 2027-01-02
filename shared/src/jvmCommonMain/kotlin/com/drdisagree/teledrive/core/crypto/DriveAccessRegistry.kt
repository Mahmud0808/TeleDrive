package com.drdisagree.teledrive.core.crypto

import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.domain.model.DriveAccess
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.runBlocking

class DriveAccessRegistry(private val channelDao: StorageChannelDao) {

    private val guestDrives: MutableMap<Long, DriveAccess> by lazy {
        ConcurrentHashMap(runBlocking { channelDao.guestDrives() }.associate { it.chatId to it.access })
    }

    fun of(chatId: Long?): DriveAccess = chatId?.let { guestDrives[it] } ?: DriveAccess.OWNER

    fun isGuest(chatId: Long?): Boolean = of(chatId) != DriveAccess.OWNER

    suspend fun set(chatId: Long, access: DriveAccess) {
        if (access == DriveAccess.OWNER) guestDrives.remove(chatId) else guestDrives[chatId] = access
        channelDao.setAccess(chatId, access)
    }

    fun forget(chatId: Long) {
        guestDrives.remove(chatId)
    }
}
