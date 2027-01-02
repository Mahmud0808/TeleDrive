package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.files.PartialDownload
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramPacer
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.data.repository.CountingScheduler
import com.drdisagree.teledrive.data.repository.FakeSettings
import com.drdisagree.teledrive.data.repository.FolderPathResolver
import com.drdisagree.teledrive.data.repository.SyncHarness
import com.drdisagree.teledrive.data.repository.TEST_CHAT
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.After

internal abstract class DownloadDestinationFixture {

    protected val harness = SyncHarness()
    protected val database = harness.database
    protected val workDir: File = Files.createTempDirectory("dest").toFile()
    protected val originalDir: File = Files.createTempDirectory("original").toFile()
    protected val saved = File(workDir, "saved.jpg")
    protected val content = byteArrayOf(1, 2, 3)
    protected val hash = Hashing.sha256(content.inputStream())
    protected val fetched = mutableListOf<String>()
    protected val writtenTo = mutableListOf<String?>()

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
        originalDir.deleteRecursively()
    }

    protected suspend fun transfer() = database.transferDao().byId("t1")!!

    protected suspend fun prepare(
        contentHash: String?,
        localPath: String? = null,
        type: TransferType = TransferType.DOWNLOAD
    ) {
        database.folderDao().upsert(
            FolderEntity(
                id = "w",
                chatId = TEST_CHAT,
                parentId = null,
                name = "Work",
                createdAt = 1,
                modifiedAt = 1
            )
        )

        database.fileDao().upsert(
            FileEntity(
                id = "f1",
                folderId = "w",
                name = "a.jpg",
                sizeBytes = content.size.toLong(),
                mimeType = "image/jpeg",
                category = FileCategory.IMAGE,
                localPath = localPath,
                contentHash = contentHash,
                chatId = TEST_CHAT,
                messageId = 10,
                remoteFileId = "r1",
                remoteUniqueId = "u1",
                backupState = BackupState.BACKED_UP,
                createdAt = 1,
                modifiedAt = 1,
                addedAt = 1
            )
        )

        database.transferDao().upsert(
            TransferEntity(
                id = "t1",
                type = type,
                fileId = "f1",
                displayName = "a.jpg",
                localPath = null,
                chatId = TEST_CHAT,
                messageId = 10,
                remoteFileId = "r1",
                sizeBytes = content.size.toLong(),
                state = TransferState.RUNNING,
                createdAt = 1,
                updatedAt = 1
            )
        )
    }

    protected fun executor(
        prefs: UserPreferences = UserPreferences(),
        copy: String? = null
    ): TransferExecutor {
        val settings = FakeSettings(prefs)
        val codec = ManifestCodec(StreamCrypto(), testDriveKeys())

        val telegram = object : TelegramClient by unused() {
            override fun downloadDocument(remoteFileId: String): Flow<TelegramDownloadEvent> {
                fetched += remoteFileId
                val file = File(workDir, "tdlib-$remoteFileId").apply { writeBytes(content) }
                return flowOf(TelegramDownloadEvent.Completed(file.absolutePath, file.length()))
            }

            override suspend fun deleteLocalCopy(remoteFileId: String) = Unit
        }

        val writer = object : DownloadWriter {
            override fun write(
                fileName: String,
                mimeType: String,
                folderPath: String?,
                body: (OutputStream) -> Unit
            ): String {
                writtenTo += folderPath
                saved.outputStream().use(body)
                return saved.absolutePath
            }

            override fun downloadRoot(): File = workDir

            override fun openPartial(
                fileName: String,
                mimeType: String,
                folderPath: String?,
                token: String?
            ): PartialDownload? = error("not used")

            override fun freeBytes(folderPath: String?): Long? = null

            override fun findCopy(
                fileName: String,
                folderPath: String?,
                sizeBytes: Long,
                contentHash: String
            ): String? = copy
        }

        val paths = object : AppStoragePaths by unused() {
            override val filesDir: File = workDir
        }

        val dispatchers = object : DispatcherProvider {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
        }

        return TransferExecutor(
            messages = namedErrorMessages(),
            storagePaths = paths,
            telegramClient = telegram,
            transferDao = database.transferDao(),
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
            downloadWriter = writer,
            fileImporter = unused(),
            settingsRepository = settings,
            filePartDao = database.filePartDao(),
            partUploader = testPartUploader(database, codec),
            partDownloader = PartDownloader(
                telegramClient = telegram,
                filePartDao = database.filePartDao(),
                streamCrypto = StreamCrypto(),
                driveKeys = testDriveKeys(),
                dispatchers = dispatchers
            ),
            previewUploader = testPreviewUploader(database),
            localCopyDeleter = unused(),
            uploadVerifier = UploadVerifier(telegram, StreamCrypto(), testDriveKeys()),
            publishScheduler = CountingScheduler(),
            pacer = TelegramPacer(),
            uploadedCopy = UploadedCopy(telegram, codec, database.filePartDao())
        )
    }
}
