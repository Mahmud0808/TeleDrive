package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.SecureFileDeleter
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.media.MediaInfo
import com.drdisagree.teledrive.core.media.MediaMetadataExtractor
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramLimits
import com.drdisagree.teledrive.core.transfer.BackupIssueNotifier
import com.drdisagree.teledrive.core.transfer.CountingBackupSessionTracker
import com.drdisagree.teledrive.core.transfer.MissingSourceCleaner
import com.drdisagree.teledrive.core.transfer.PartUploader
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.core.transfer.UploadedCopy
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.Exclusion
import com.drdisagree.teledrive.domain.model.ExclusionType
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.domain.usecase.DecideBackupActionUseCase
import com.drdisagree.teledrive.domain.usecase.EvaluateExclusionsUseCase
import com.drdisagree.teledrive.domain.usecase.ValidateUploadUseCase
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import org.junit.After

internal abstract class BackupScanFixture {

    protected val harness = SyncHarness()
    protected val database = harness.database
    protected val root: File = Files.createTempDirectory("storage").toFile()
    protected val media = File(root, "WhatsApp/Media").apply { mkdirs() }
    protected val downloads = File(media, "TeleDrive")
    protected var kicks = 0
        private set
    protected val reported = mutableSetOf<Long>()

    @After
    fun tearDown() {
        harness.close()
        root.deleteRecursively()
    }

    protected suspend fun localOnly(file: File): String {
        val id = database.fileDao().byLocalPath(file.absolutePath, TEST_CHAT)!!.id
        database.transferDao().deleteForFiles(listOf(id))
        database.fileDao().setBackupState(id, BackupState.FAILED)

        return id
    }

    protected fun transfers() = TransferRepositoryImpl(
        transferDao = database.transferDao(),
        fileDao = database.fileDao(),
        telegramClient = object : TelegramClient by unused() {
            override suspend fun getLimits() = TelegramLimits.REGULAR
        },
        transferScheduler = object : TransferScheduler {
            override fun kick(allowMetered: Boolean) {
                kicks++
            }

            override fun rekick(allowMetered: Boolean) = kick(allowMetered)
        },
        settingsRepository = harness.settings,
        validateUpload = ValidateUploadUseCase(),
        driveKeys = harness.driveKeys,
        storageInspector = StorageInspector(paths),
        backupSessionTracker = CountingBackupSessionTracker(
            database.transferDao(),
            database.backupDao()
        ),
        missingSourceCleaner = MissingSourceCleaner(
            fileDao = database.fileDao(),
            transferDao = database.transferDao(),
            backupDao = database.backupDao(),
            partUploader = PartUploader(
                storagePaths = unused(),
                telegramClient = unused(),
                filePartDao = database.filePartDao(),
                manifestCodec = ManifestCodec(StreamCrypto(), testDriveKeys()),
                streamCrypto = StreamCrypto(),
                driveKeys = testDriveKeys(),
                thumbnailStore = unused(),
                dispatchers = unused(),
                pendingDeleteDao = database.pendingDeleteDao(),
                publishScheduler = unused()
            ),
            thumbnailDao = database.thumbnailDao(),
            secureFileDeleter = SecureFileDeleter(),
            backupSessionTracker = CountingBackupSessionTracker(
                database.transferDao(),
                database.backupDao()
            ),
            storagePaths = paths
        )
    )

    private val paths = object : AppStoragePaths by unused() {
        override val filesDir: File = root
        override val externalStorageRoot: File = root
    }

    protected fun backups(
        exclude: String?,
        capturedAt: Long? = null,
        replacing: Boolean = false,
        otherFolders: Map<Long, File> = emptyMap(),
        pausedChat: Long? = null,
        onRegister: () -> Unit = {}
    ) = BackupRepositoryImpl(
        backupDao = database.backupDao(),
        fileDao = database.fileDao(),
        transferDao = database.transferDao(),
        transferRepository = transfers(),
        backupSessionTracker = CountingBackupSessionTracker(
            database.transferDao(),
            database.backupDao()
        ),
        exclusionRepository = object : ExclusionRepository by unused() {
            override suspend fun getEnabled(chatId: Long) = listOfNotNull(
                exclude?.takeIf { chatId == TEST_CHAT }
                    ?.let { Exclusion("x", ExclusionType.FOLDER_PATH, it, true, 1) }
            )
        },
        settingsRepository = harness.settings,
        decideBackupAction = DecideBackupActionUseCase(EvaluateExclusionsUseCase()),
        mediaMetadataExtractor = object : MediaMetadataExtractor {
            override fun extract(file: File, mimeType: String): MediaInfo {
                onRegister()
                return MediaInfo(null, null, null, capturedAt)
            }
        },
        folderPathResolver = harness.folderPaths,
        fileRepository = object : FileRepository by unused() {
            override suspend fun reviveTrashedCopy(
                localPath: String,
                folderId: suspend () -> String?
            ) = null
        },
        trashRepository = object : TrashRepository by unused() {
            override suspend fun moveFilesToTrash(ids: List<String>): AppResult<Unit> {
                database.fileDao().moveToTrash(ids, System.currentTimeMillis())
                return AppResult.Success(Unit)
            }
        },
        channelRepository = object : ChannelRepository by unused() {
            override fun observeChannels() = flowOf(
                (listOf(channel(TEST_CHAT, media, replacing)) +
                        otherFolders.map { (chatId, folder) -> channel(chatId, folder, false) })
                    .map { it.copy(backupPaused = it.chatId == pausedChat) }
            )
        },
        storagePaths = paths,
        dispatchers = object : DispatcherProvider {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
        },
        emptyBackupFolders = EmptyBackupFolders(
            database.folderDao(),
            database.fileDao(),
            database.folderTombstoneDao(),
            harness.scheduler
        ),
        downloadWriter = object : DownloadWriter by unused() {
            override fun downloadRoot() = downloads
        },
        issueNotifier = object : BackupIssueNotifier {
            override suspend fun foldersUnreadable(chatId: Long) {
                reported += chatId
            }

            override fun foldersReadable(chatId: Long) {
                reported -= chatId
            }
        },
        uploadedCopy = UploadedCopy(harness.telegram, harness.codec, database.filePartDao())
    )

    private fun channel(chatId: Long, folder: File, replacing: Boolean) = DriveChannel(
        chatId = chatId,
        title = "Drive $chatId",
        fileCount = 0,
        remoteFileCount = 0,
        storedBytes = 0,
        backupFolders = setOf(folder.absolutePath),
        replacingBackupFolders = if (replacing) setOf(folder.absolutePath) else emptySet(),
        photoPath = null,
        isActive = chatId == TEST_CHAT,
        isIndexed = true,
        lastOpenedAt = 0
    )
}
