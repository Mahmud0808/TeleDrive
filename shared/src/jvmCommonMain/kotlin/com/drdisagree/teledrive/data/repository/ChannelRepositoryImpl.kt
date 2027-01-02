package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import com.drdisagree.teledrive.core.telegram.StorageChannel
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.DriveSort
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Switching only points the app at another chat id; nothing is deleted or downloaded again. */
class ChannelRepositoryImpl(
    private val channelDao: StorageChannelDao,
    private val telegramClient: TelegramClient,
    private val settingsRepository: SettingsRepository,
    private val syncRepository: SyncRepository,
    private val channelOwnership: ChannelOwnership,
    private val exclusionRepository: ExclusionRepository,
    private val photoPreparer: ChannelPhotoPreparer,
    private val storagePaths: AppStoragePaths,
    private val driveKeys: DriveKeys,
    private val driveDataCleaner: DriveDataCleaner
) : ChannelRepository {

    private val leaving = ConcurrentHashMap.newKeySet<Long>()
    private val registering = Mutex()

    override fun observeChannels(): Flow<List<DriveChannel>> = combine(
        channelDao.observeAll(),
        settingsRepository.preferences.map { it.storageChatId },
        syncRepository.lockedFileCounts,
        driveKeys.changes
    ) { channels, activeId, locked, _ ->
        channels.map { channel -> channel.toDomain(activeId, locked[channel.chatId] ?: 0) }
    }

    override suspend fun refresh(namedFirst: Boolean): AppResult<List<DriveChannel>> = runTelegram {
        val remote = discoverChannels(namedFirst)
            ?: return@runTelegram AppResult.Failure(
                AppError.TelegramError(TelegramException.TIMEOUT_CODE, "Telegram did not respond")
            )

        val now = System.currentTimeMillis()
        for (channel in remote) {
            val known = channelDao.byId(channel.chatId)
            if (known == null) {
                addIfNew(channel)
            } else {
                if (known.title != channel.title) {
                    channelDao.setTitle(channel.chatId, channel.title)
                }
                if (known.remoteFileCount != channel.documentCount) {
                    channelDao.setRemoteFileCount(channel.chatId, channel.documentCount)
                }
            }

            driveKeys.access.set(channel.chatId, channel.access)
            seedDefaultsOnce(channel.chatId)
            refreshPhoto(channel.chatId)
        }

        val activeId = settingsRepository.preferences.first().storageChatId
        if (activeId != null && channelDao.byId(activeId)?.lastOpenedAt == 0L) {
            channelDao.touch(activeId, now)
        }

        val remoteIds = remote.map { it.chatId }.toSet()
        channelDao.all()
            .filter { it.chatId !in remoteIds && it.chatId != activeId }
            .forEach { stale ->
                if (telegramClient.chatExists(stale.chatId) == false) {
                    SafeLog.w(TAG, "Dropping a drive no longer on the account #${stale.chatId}")
                    forget(stale.chatId)
                }
            }

        AppResult.Success(channelDao.all().map { it.toDomain(activeId) })
    }

    /**
     * Right after sign in TDLib has not loaded the chat list, so discovery retries until every
     * known drive is found.
     */
    private suspend fun discoverChannels(namedFirst: Boolean): List<StorageChannel>? {
        val knownIds = channelDao.all().map { it.chatId }
        val found = try {
            scanForChannels(knownIds, namedFirst)
        } catch (e: TelegramException) {
            if (!e.isTimeout) throw e
            SafeLog.w(TAG, "Telegram stopped answering during drive discovery")
            return null
        }

        if (found.isEmpty()) SafeLog.d(TAG, "No drive channels found on this account")
        return found
    }

    private suspend fun scanForChannels(
        knownIds: List<Long>,
        namedFirst: Boolean
    ): List<StorageChannel> {
        var pass = telegramClient.listStorageChannels(knownIds, namedFirst)

        repeat(DISCOVERY_RETRIES) {
            if (pass.isEmpty() || pass.map { it.chatId }.containsAll(knownIds)) return pass

            delay(DISCOVERY_RETRY_MS.milliseconds)
            pass = telegramClient.listStorageChannels(knownIds, namedFirst)
        }

        return pass
    }

    override suspend fun refreshKnown(): AppResult<Unit> = runTelegram {
        for (channel in channelDao.all()) {
            telegramClient.driveAccess(channel.chatId)?.let { driveKeys.access.set(channel.chatId, it) }
            seedDefaultsOnce(channel.chatId)
            refreshPhoto(channel.chatId)
        }

        AppResult.Success(Unit)
    }

    override suspend fun activeDriveMissing(): Boolean {
        val activeId = settingsRepository.preferences.first().storageChatId ?: return false
        return runCatching { telegramClient.chatExists(activeId) }.getOrNull() == false
    }

    override fun lostDrives(): Flow<Long> = telegramClient.driveAccessChanges()
        .filter { channelDao.byId(it.chatId) != null }
        .mapNotNull { change ->
            change.access?.let { applyAccess(change.chatId, it) }
            change.chatId.takeIf { change.access == null && isLost(it) }
        }

    override fun newSharedDrives(): Flow<DriveChannel> = channelFlow {
        launch {
            val known = channelDao.all().map { it.chatId }.toSet()
            skipFailures { telegramClient.sharedDrives(known) }.orEmpty().forEach { send(it) }
        }

        telegramClient.driveAccessChanges()
            .filter { it.access != null && it.access != DriveAccess.OWNER && channelDao.byId(it.chatId) == null }
            .collect { change ->
                launch {
                    delay(SHARE_SETTLE_MS.milliseconds)
                    skipFailures { telegramClient.sharedDrive(change.chatId) }?.let { send(it) }
                }
            }
    }.mapNotNull { channel -> addShared(channel) }

    private suspend fun addShared(channel: StorageChannel): DriveChannel? {
        if (!addIfNew(channel)) return null

        driveKeys.access.set(channel.chatId, channel.access)
        seedDefaultsOnce(channel.chatId)
        refreshPhoto(channel.chatId)
        SafeLog.d(TAG, "Added a drive shared with this account")
        return channelDao.byId(channel.chatId)?.toDomain(activeId = null)
    }

    private suspend fun addIfNew(channel: StorageChannel): Boolean = registering.withLock {
        val isNew = channelDao.byId(channel.chatId) == null
        if (isNew) {
            channelDao.upsert(
                StorageChannelEntity(
                    chatId = channel.chatId,
                    title = channel.title,
                    remoteFileCount = channel.documentCount,
                    encryptUploads = false,
                    access = channel.access,
                    addedAt = System.currentTimeMillis(),
                    lastOpenedAt = 0
                )
            )
        }

        isNew
    }

    private suspend fun <T> skipFailures(block: suspend () -> T): T? = try {
        block()
    } catch (e: TelegramException) {
        SafeLog.w(TAG, "Looking for shared drives failed with ${e.code}")
        null
    }

    private suspend fun applyAccess(chatId: Long, access: DriveAccess) {
        if (driveKeys.access.of(chatId) != access) driveKeys.access.set(chatId, access)
    }

    private suspend fun isLost(chatId: Long): Boolean =
        telegramClient.chatExists(chatId) == false &&
                chatId !in leaving &&
                channelDao.byId(chatId) != null

    override suspend fun pruneDeleted(): AppResult<Int> = runTelegram {
        var removed = 0
        for (channel in channelDao.all()) {
            if (telegramClient.chatExists(channel.chatId) == false) {
                forget(channel.chatId)
                removed++
                SafeLog.d(TAG, "Dropped a drive whose channel is gone")
            }
        }

        val activeId = settingsRepository.preferences.first().storageChatId
        if (removed > 0 && activeId != null && channelDao.fileCount(activeId) == 0) {
            channelDao.touch(activeId, System.currentTimeMillis())
            seedDefaultsOnce(activeId)
            syncRepository.fullResync()
        }

        AppResult.Success(removed)
    }

    override suspend fun create(label: String): AppResult<DriveChannel> = runTelegram {
        val created = telegramClient.createStorageChannel(label)
        val now = System.currentTimeMillis()
        channelDao.upsert(
            StorageChannelEntity(
                chatId = created.chatId,
                title = created.title,
                encryptUploads = false,
                addedAt = now,
                lastOpenedAt = 0
            )
        )

        seedDefaultsOnce(created.chatId)
        SafeLog.d(TAG, "Registered a new drive channel")
        AppResult.Success(channelDao.byId(created.chatId)!!.toDomain(activeId = null))
    }

    override suspend fun switchTo(chatId: Long, index: Boolean): AppResult<Unit> {
        val current = settingsRepository.preferences.first().storageChatId
        if (current == chatId) return AppResult.Success(Unit)

        val known = channelDao.byId(chatId) ?: return AppResult.Failure(AppError.NotFound)
        settingsRepository.update { it.copy(storageChatId = chatId) }
        channelDao.touch(chatId, System.currentTimeMillis())
        if (!driveKeys.access.isGuest(chatId)) channelOwnership.claimUnowned(chatId)
        seedDefaultsOnce(chatId)

        if (!index) return AppResult.Success(Unit)

        return if (channelDao.fileCount(chatId) == 0) {
            when (val result = syncRepository.fullResync()) {
                is AppResult.Success -> AppResult.Success(Unit)
                is AppResult.Failure -> AppResult.Failure(result.error)
            }
        } else {
            SafeLog.d(TAG, "Switched to an already indexed drive")
            AppResult.Success(Unit)
        }.also { if (known.lastOpenedAt == 0L) syncRepository.incrementalSync() }
    }

    override suspend fun rename(chatId: Long, label: String): AppResult<Unit> = runOwned(chatId) {
        val title = telegramClient.renameStorageChannel(chatId, label)
        channelDao.setTitle(chatId, title)
        AppResult.Success(Unit)
    }

    override suspend fun setPhoto(chatId: Long, imagePath: String?): AppResult<Unit> {
        if (imagePath == null) return uploadPhoto(chatId, null)

        val prepared = photoFile(chatId)
        val ready = withContext(Dispatchers.IO) { photoPreparer.prepare(File(imagePath), prepared) }
        if (!ready) return AppResult.Failure(AppError.ImageUnreadable)
        return uploadPhoto(chatId, prepared)
    }

    override suspend fun setGeneratedPhoto(
        chatId: Long,
        pixels: IntArray,
        size: Int
    ): AppResult<Unit> {
        val prepared = photoFile(chatId)
        val ready = withContext(Dispatchers.IO) {
            photoPreparer.encode(pixels, size, size, prepared)
        }
        if (!ready) return AppResult.Failure(AppError.ImageUnreadable)
        return uploadPhoto(chatId, prepared)
    }

    private fun photoFile(chatId: Long): File =
        File(storagePaths.cacheDir, "$PHOTO_DIR/$chatId-${System.currentTimeMillis()}.jpg")

    private suspend fun uploadPhoto(chatId: Long, prepared: File?): AppResult<Unit> = runOwned(chatId) {
        val path = telegramClient.setChannelPhoto(chatId, prepared?.absolutePath)
        if (prepared == null || path != null) {
            channelDao.setPhotoPath(chatId, path)
            prepared?.delete()
        }

        AppResult.Success(Unit)
    }

    override suspend fun deleteRemotely(chatId: Long): AppResult<Unit> {
        if (channelDao.all().size <= 1) {
            return AppResult.Failure(AppError.LastDriveRemaining)
        }

        return deleteConfirmed(chatId)
    }

    private suspend fun deleteConfirmed(chatId: Long): AppResult<Unit> = try {
        leaving += chatId
        runTelegram { leaveAndForget(chatId) }
    } finally {
        leaving -= chatId
    }

    private suspend fun leaveAndForget(chatId: Long): AppResult<Unit> {
        try {
            if (driveKeys.access.isGuest(chatId)) {
                telegramClient.leaveStorageChannel(chatId)
            } else {
                telegramClient.deleteStorageChannel(chatId)
            }
        } catch (e: TelegramException) {
            if (telegramClient.chatExists(chatId) != false) throw e
            SafeLog.w(TAG, "Drive channel was already gone, removing it here")
        }

        forget(chatId)
        return AppResult.Success(Unit)
    }

    /**
     * The first drive to ask adopts folders configured in the device preferences, so an upgrade
     * keeps them.
     */
    override suspend fun backupFolders(chatId: Long): Set<String> {
        val row = channelDao.byId(chatId)?.takeIf { driveKeys.canEdit(chatId) } ?: return emptySet()
        val stored = row.backupFolders.toFolderSet()
        if (stored.isNotEmpty()) return stored

        if (driveKeys.access.isGuest(chatId)) return emptySet()

        val legacy = settingsRepository.preferences.first().backupFolders
        if (legacy.isEmpty()) return emptySet()
        setBackupFolders(chatId, legacy)
        settingsRepository.update { it.copy(backupFolders = emptySet()) }
        SafeLog.d(TAG, "Adopted ${legacy.size} backup folders from device settings")
        return legacy
    }

    override suspend fun setBackupFolders(chatId: Long, folders: Set<String>) {
        channelDao.setBackupFolders(chatId, folders.joinToString(FOLDER_SEPARATOR))

        val paused = pausedBackupFolders(chatId)
        if (paused.any { it !in folders }) {
            channelDao.setPausedBackupFolders(
                chatId,
                paused.intersect(folders).joinToString(FOLDER_SEPARATOR)
            )
        }

        val replacing = replacingBackupFolders(chatId)
        if (replacing.any { it !in folders }) {
            channelDao.setReplacingBackupFolders(
                chatId,
                replacing.intersect(folders).joinToString(FOLDER_SEPARATOR)
            )
        }
    }

    override suspend fun activeBackupFolders(chatId: Long): Set<String> =
        backupFolders(chatId) - pausedBackupFolders(chatId)

    override suspend fun setBackupFolderPaused(chatId: Long, folder: String, paused: Boolean) {
        val current = pausedBackupFolders(chatId)
        val updated = if (paused) current + folder else current - folder
        if (updated == current) return
        channelDao.setPausedBackupFolders(chatId, updated.joinToString(FOLDER_SEPARATOR))
    }

    override suspend fun setBackupPaused(chatId: Long, paused: Boolean) {
        channelDao.setBackupPaused(chatId, paused)
    }

    override suspend fun setEncryptUploads(chatId: Long, encrypt: Boolean) {
        channelDao.setEncryptUploads(chatId, encrypt)
    }

    override fun observeActiveSort(): Flow<DriveSort> = combine(
        channelDao.observeAll(),
        settingsRepository.preferences
    ) { channels, prefs ->
        val active = channels.firstOrNull { it.chatId == prefs.storageChatId }

        DriveSort(
            fileField = active?.fileSortField ?: prefs.sortField,
            fileDirection = active?.fileSortDirection ?: prefs.sortDirection,
            folderField = active?.folderSortField ?: prefs.folderSortField,
            folderDirection = active?.folderSortDirection ?: prefs.folderSortDirection
        )
    }.distinctUntilChanged()

    override suspend fun setActiveFileSort(field: FileSortField, direction: SortDirection) {
        val activeId = settingsRepository.preferences.first().storageChatId
        if (activeId != null && channelDao.setFileSort(activeId, field, direction) > 0) return

        settingsRepository.update { it.copy(sortField = field, sortDirection = direction) }
    }

    override suspend fun setActiveFolderSort(field: FileSortField, direction: SortDirection) {
        val activeId = settingsRepository.preferences.first().storageChatId
        if (activeId != null && channelDao.setFolderSort(activeId, field, direction) > 0) return

        settingsRepository.update { it.copy(folderSortField = field, folderSortDirection = direction) }
    }

    private suspend fun pausedBackupFolders(chatId: Long): Set<String> =
        channelDao.byId(chatId)?.pausedBackupFolders?.toFolderSet().orEmpty()

    override suspend fun replacingBackupFolders(chatId: Long): Set<String> =
        channelDao.byId(chatId)?.replacingBackupFolders?.toFolderSet().orEmpty()

    override suspend fun setBackupFolderReplacing(chatId: Long, folder: String, replacing: Boolean) {
        val current = replacingBackupFolders(chatId)
        val updated = if (replacing) current + folder else current - folder
        if (updated == current) return

        channelDao.setReplacingBackupFolders(chatId, updated.joinToString(FOLDER_SEPARATOR))
    }

    /**
     * Fetched on every refresh so a changed picture propagates; a failed fetch keeps the last one.
     */
    private suspend fun refreshPhoto(chatId: Long) {
        val current = runCatching { telegramClient.fetchChannelPhoto(chatId) }
            .getOrElse { return }
        if (current != channelDao.byId(chatId)?.photoPath) {
            channelDao.setPhotoPath(chatId, current)
        }
    }

    private suspend fun seedDefaultsOnce(chatId: Long) {
        if (channelDao.byId(chatId)?.defaultsSeeded != false) return
        exclusionRepository.ensureDefaults(chatId)
        channelDao.markDefaultsSeeded(chatId)
    }

    private suspend fun forget(chatId: Long) {
        driveDataCleaner.clear(chatId)
        channelDao.delete(chatId)
        driveKeys.access.forget(chatId)

        if (settingsRepository.preferences.first().storageChatId == chatId) {
            val fallback = channelDao.all().minByOrNull { driveKeys.access.of(it.chatId) }
            settingsRepository.update { it.copy(storageChatId = fallback?.chatId) }
            fallback?.takeUnless { driveKeys.access.isGuest(it.chatId) }
                ?.let { channelOwnership.claimUnowned(it.chatId) }
        }

        driveDataCleaner.clearDownloads(chatId)
        SafeLog.d(TAG, "Removed a drive from this device")
    }

    private suspend fun StorageChannelEntity.toDomain(
        activeId: Long?,
        lockedFiles: Int = 0
    ) = DriveChannel(
        chatId = chatId,
        title = title,
        fileCount = channelDao.fileCount(chatId),
        remoteFileCount = remoteFileCount,
        storedBytes = channelDao.storedBytes(chatId),
        backupFolders = backupFolders.toFolderSet(),
        pausedBackupFolders = pausedBackupFolders.toFolderSet(),
        replacingBackupFolders = replacingBackupFolders.toFolderSet(),
        backupPaused = backupPaused,
        ownKey = driveKeys.usesOwnKey(chatId),
        keyReady = driveKeys.keyReady(chatId),
        encryptUploads = driveKeys.encryptsUploads(chatId),
        photoPath = photoPath?.takeIf { File(it).exists() },
        isActive = chatId == activeId,
        isIndexed = lastOpenedAt > 0 || channelDao.fileCount(chatId) > 0,
        lastOpenedAt = lastOpenedAt,
        lockedFiles = lockedFiles,
        access = access,
        canEdit = driveKeys.canEdit(chatId)
    )

    private fun String.toFolderSet(): Set<String> =
        split(FOLDER_SEPARATOR).filter { it.isNotBlank() }.toSet()

    private inline fun runOwned(chatId: Long, block: () -> AppResult<Unit>): AppResult<Unit> =
        if (driveKeys.access.isGuest(chatId)) {
            AppResult.Failure(AppError.DriveNotOwned)
        } else {
            runTelegram(block)
        }

    private inline fun <T> runTelegram(block: () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (e: TelegramException) {
        AppResult.Failure(
            if (e.isChannelLimit) {
                AppError.ChannelLimitReached
            } else if (e.isRateLimit) {
                AppError.RateLimited(e.retryAfterSeconds ?: 0)
            } else {
                AppError.TelegramError(e.code, e.message)
            }
        )
    }

    private companion object {
        const val TAG = "ChannelRepository"
        const val PHOTO_DIR = "drive-photos"
        const val DISCOVERY_RETRIES = 3
        const val DISCOVERY_RETRY_MS = 1_500L
        const val SHARE_SETTLE_MS = 1_500L
        const val FOLDER_SEPARATOR = "\n"
    }
}
