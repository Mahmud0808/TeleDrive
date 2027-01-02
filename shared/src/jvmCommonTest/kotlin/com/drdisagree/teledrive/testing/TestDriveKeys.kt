package com.drdisagree.teledrive.testing

import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.data.local.dao.DriveAccessRow
import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.domain.repository.SettingsRepository

internal fun testDriveKeys(
    keys: WrappedKeyRepository = unused(),
    settings: SettingsRepository = unused(),
    channelDao: StorageChannelDao = sharedKeyChannels(emptySet())
): DriveKeys = DriveKeys(keys, channelDao, settings)

internal fun sharedKeyChannels(chatIds: Set<Long>): StorageChannelDao =
    object : StorageChannelDao by unused() {
        override suspend fun guestDrives(): List<DriveAccessRow> = emptyList()
        override suspend fun ownKeyChatIds(): List<Long> = emptyList()
        override suspend fun sharedKeyChatIds(): List<Long> = chatIds.toList()
        override suspend fun shareKeyWithUntouchedDrives() = Unit
        override suspend fun byId(chatId: Long): StorageChannelEntity? = null
    }
