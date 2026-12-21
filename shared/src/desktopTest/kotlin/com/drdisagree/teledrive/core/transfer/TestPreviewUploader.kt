package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.media.ThumbnailMemoryCache
import com.drdisagree.teledrive.core.media.ThumbnailStore
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.data.repository.FileManifestPublisher
import com.drdisagree.teledrive.data.repository.FolderPathResolver
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused

internal fun testPreviewUploader(
    database: TeleDriveDatabase,
    telegram: TelegramClient = unused(),
    thumbnails: ThumbnailStore = unused()
): PreviewUploader = PreviewUploader(
    telegramClient = telegram,
    driveKeys = testDriveKeys(),
    streamCrypto = StreamCrypto(),
    thumbnailStore = thumbnails,
    storagePaths = unused(),
    fileDao = database.fileDao(),
    thumbnailDao = database.thumbnailDao(),
    thumbnailMemoryCache = object : ThumbnailMemoryCache {
        override fun remove(fileId: String) = Unit
        override fun clear() = Unit
    },
    manifestPublisher = FileManifestPublisher(
        telegram,
        ManifestCodec(StreamCrypto(), testDriveKeys()),
        FolderPathResolver(
            database.folderDao(),
            ActiveChannel(unused()),
            database.folderTombstoneDao()
        ),
        database.filePartDao(),
        database.captionOverrideDao()
    )
)
