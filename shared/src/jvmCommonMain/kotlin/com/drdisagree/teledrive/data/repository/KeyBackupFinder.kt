package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.KeyBackupCodec
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.repository.KeyBackupRepositoryImpl.Companion.BACKUP_MARKER
import com.drdisagree.teledrive.data.repository.KeyBackupRepositoryImpl.Companion.isBackup
import com.drdisagree.teledrive.data.repository.KeyBackupRepositoryImpl.Companion.isOwnKeyBackup
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull

class KeyBackupFinder(
    private val telegramClient: TelegramClient,
    private val driveKeys: DriveKeys,
    private val channelDao: StorageChannelDao,
    private val manifestCodec: ManifestCodec
) {

    private val lastFound = ConcurrentHashMap<Long, RemoteDocument>()

    suspend fun find(chatId: Long): RemoteDocument? {
        lastFound.remove(chatId)

        val found = when {
            driveKeys.usesOwnKey(chatId) -> inDrive(chatId, ownKey = true)
            driveKeys.usesSharedKey(chatId) -> sharedIn(listOf(chatId) + otherDrives(chatId))
            else -> inUnmarkedDrive(chatId)
        }

        return found?.also { lastFound[chatId] = it }
    }

    suspend fun lastFoundOrFind(chatId: Long): RemoteDocument? {
        val known = lastFound[chatId]?.takeIf { fits(chatId, it) }
        val current = known?.let { telegramClient.getDocument(it.chatId, it.messageId) }

        return current?.takeIf { isBackup(it) } ?: find(chatId)
    }

    suspend fun inDrive(chatId: Long, ownKey: Boolean): RemoteDocument? =
        backupIn(chatId, ownKey, readAll = mustExist(chatId, ownKey))

    suspend fun sharedElsewhere(chatId: Long): RemoteDocument? = sharedIn(otherDrives(chatId))

    private fun fits(chatId: Long, backup: RemoteDocument): Boolean = when {
        driveKeys.usesOwnKey(chatId) -> isOwnKeyBackup(backup)
        driveKeys.usesSharedKey(chatId) -> !isOwnKeyBackup(backup)
        else -> true
    }

    private fun mustExist(chatId: Long, ownKey: Boolean): Boolean =
        if (ownKey) driveKeys.usesOwnKey(chatId) && !driveKeys.hasOwnKey(chatId)
        else driveKeys.usesSharedKey(chatId) && !driveKeys.hasSharedKey(chatId)

    private suspend fun otherDrives(chatId: Long): List<Long> {
        if (driveKeys.access.isGuest(chatId)) return emptyList()

        return channelDao.all().map { it.chatId }
            .filter { it != chatId && !driveKeys.usesOwnKey(it) && !driveKeys.access.isGuest(it) }
    }

    private suspend fun sharedIn(drives: List<Long>): RemoteDocument? =
        drives.firstNotNullOfOrNull { backupIn(it, ownKey = false, readAll = false) }
            ?: drives.filter { mustExist(it, ownKey = false) }
                .firstNotNullOfOrNull { backupIn(it, ownKey = false, readAll = true) }

    private suspend fun inUnmarkedDrive(chatId: Long): RemoteDocument? {
        var sharedBackup: RemoteDocument? = null
        var holdsSharedKeyFiles = false

        val ownBackup = documents(chatId, readAll = false).mapNotNull { documents ->
            val backups = documents.filter { isBackup(it) }

            sharedBackup = sharedBackup ?: backups.firstOrNull()
            holdsSharedKeyFiles = holdsSharedKeyFiles ||
                    documents.any { manifestCodec.usesSharedKey(it.caption) }

            backups.firstOrNull { isOwnKeyBackup(it) }
        }.firstOrNull()

        return ownBackup
            ?: sharedBackup
            ?: if (holdsSharedKeyFiles) sharedElsewhere(chatId) else null
    }

    private suspend fun backupIn(chatId: Long, ownKey: Boolean, readAll: Boolean): RemoteDocument? =
        documents(chatId, readAll).mapNotNull { documents ->
            documents.firstOrNull { isBackup(it) && isOwnKeyBackup(it) == ownKey }
        }.firstOrNull()

    private fun documents(chatId: Long, readAll: Boolean): Flow<List<RemoteDocument>> = flow {
        var page = telegramClient.fetchDocuments(chatId, 0L, PAGE_SIZE)
        emit(page.documents)
        if (page.nextFromMessageId == 0L) return@flow

        val tagged = telegramClient.findTagged(
            chatId,
            BACKUP_MARKER,
            KeyBackupCodec.BACKUP_FILE_NAME,
            ::isBackup
        )
        emit(tagged.orEmpty())
        if (tagged != null && !readAll) return@flow

        var before = Long.MAX_VALUE
        while (page.nextFromMessageId in 1 until before) {
            before = page.nextFromMessageId
            page = telegramClient.fetchDocuments(chatId, before, PAGE_SIZE)
            emit(page.documents)
        }
    }

    private companion object {
        const val PAGE_SIZE = 100
    }
}
