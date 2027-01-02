package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.SecureFileDeleter
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.media.ThumbnailMemoryCache
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.transfer.MissingSourceCleaner
import com.drdisagree.teledrive.core.transfer.NoOpBackupSessionTracker
import com.drdisagree.teledrive.core.transfer.testPartUploader
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal fun SyncHarness.driveDataCleaner(
    telegram: TelegramClient = unused(),
    memoryCache: ThumbnailMemoryCache = object : ThumbnailMemoryCache {
        override fun remove(fileId: String) = Unit
        override fun clear() = Unit
    }
): DriveDataCleaner {
    val dispatchers = object : DispatcherProvider by unused() {
        override val io: CoroutineDispatcher = Dispatchers.IO
    }

    return DriveDataCleaner(
        storagePaths = storagePaths,
        telegramClient = telegram,
        channelDao = database.storageChannelDao(),
        fileDao = database.fileDao(),
        filePartDao = database.filePartDao(),
        thumbnailDao = database.thumbnailDao(),
        cacheDao = database.cacheDao(),
        transferDao = database.transferDao(),
        pendingDeleteDao = database.pendingDeleteDao(),
        captionOverrideDao = database.captionOverrideDao(),
        thumbnailMemoryCache = memoryCache,
        missingSourceCleaner = MissingSourceCleaner(
            fileDao = database.fileDao(),
            transferDao = database.transferDao(),
            backupDao = database.backupDao(),
            partUploader = testPartUploader(database, codec, storagePaths, dispatchers),
            thumbnailDao = database.thumbnailDao(),
            secureFileDeleter = SecureFileDeleter(),
            backupSessionTracker = NoOpBackupSessionTracker(),
            storagePaths = storagePaths
        ),
        backupSessionTracker = NoOpBackupSessionTracker(),
        secureFileDeleter = SecureFileDeleter()
    )
}
