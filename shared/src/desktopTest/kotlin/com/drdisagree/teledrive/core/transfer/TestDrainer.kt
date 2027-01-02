package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.crypto.SecureFileDeleter
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.FileImporter
import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramPacer
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.data.repository.CountingScheduler
import com.drdisagree.teledrive.data.repository.FakeSettings
import com.drdisagree.teledrive.data.repository.FolderPathResolver
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused

internal fun testDrainer(
    database: TeleDriveDatabase,
    prefs: UserPreferences = UserPreferences(),
    charging: Boolean = true,
    network: NetworkStatus = NetworkStatus.UNMETERED,
    resume: BackupResumeScheduler = RecordingBackupResumeScheduler(),
    telegram: TelegramClient = unused(),
    waits: RateLimitWaits = RateLimitWaits(),
    storagePaths: AppStoragePaths = unused(),
    dispatchers: DispatcherProvider = unused()
): TransferQueueDrainer {
    val transfers = database.transferDao()
    val settings = FakeSettings(prefs.copy(transferRetryCount = 0))
    val codec = ManifestCodec(StreamCrypto(), testDriveKeys())

    val partUploader = testPartUploader(database, codec, storagePaths, dispatchers)

    val executor = TransferExecutor(
        messages = namedErrorMessages(),
        storagePaths = unused(),
        telegramClient = telegram,
        transferDao = transfers,
        fileDao = database.fileDao(),
        backupDao = database.backupDao(),
        manifestCodec = codec,
        folderPathResolver = FolderPathResolver(
            database.folderDao(),
            ActiveChannel(settings),
            database.folderTombstoneDao()
        ),
        thumbnailStore = unused(),
        streamCrypto = StreamCrypto(),
        driveKeys = testDriveKeys(settings = settings),
        downloadWriter = unused(),
        fileImporter = unstagedImporter(),
        settingsRepository = settings,
        filePartDao = database.filePartDao(),
        partUploader = partUploader,
        partDownloader = PartDownloader(
            unused(), database.filePartDao(), StreamCrypto(), testDriveKeys(), unused()
        ),
        previewUploader = testPreviewUploader(database),
        localCopyDeleter = unused(),
        uploadVerifier = UploadVerifier(unused(), StreamCrypto(), testDriveKeys()),
        publishScheduler = CountingScheduler(),
        pacer = TelegramPacer(),
        uploadedCopy = UploadedCopy(telegram, codec, database.filePartDao())
    )

    return TransferQueueDrainer(
        transferDao = transfers,
        fileDao = database.fileDao(),
        transferExecutor = executor,
        backupSessionTracker = NoOpBackupSessionTracker(),
        settingsRepository = settings,
        networkMonitor = FakeNetworkMonitor(network),
        powerMonitor = FakePowerMonitor(charging),
        backupResumeScheduler = resume,
        damagedUploadNotifier = { _, _ -> },
        missingSourceCleaner = MissingSourceCleaner(
            fileDao = database.fileDao(),
            transferDao = transfers,
            backupDao = database.backupDao(),
            partUploader = partUploader,
            thumbnailDao = database.thumbnailDao(),
            secureFileDeleter = SecureFileDeleter(),
            backupSessionTracker = NoOpBackupSessionTracker(),
            storagePaths = unused()
        ),
        rateLimitWaits = waits
    )
}

private fun unstagedImporter(): FileImporter = object : FileImporter by unused() {
    override fun isStaged(path: String) = false
}

internal fun testPartUploader(
    database: TeleDriveDatabase,
    codec: ManifestCodec,
    storagePaths: AppStoragePaths = unused(),
    dispatchers: DispatcherProvider = unused()
): PartUploader =
    PartUploader(
        storagePaths = storagePaths,
        telegramClient = unused(),
        filePartDao = database.filePartDao(),
        manifestCodec = codec,
        streamCrypto = StreamCrypto(),
        driveKeys = testDriveKeys(),
        thumbnailStore = unused(),
        dispatchers = dispatchers,
        pendingDeleteDao = database.pendingDeleteDao(),
        publishScheduler = unused()
    )
