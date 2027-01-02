package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.KeyUnavailableException
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.core.files.FileCopyReplacer
import com.drdisagree.teledrive.core.files.FileImporter
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.files.LocalCopyDeleter
import com.drdisagree.teledrive.core.files.OnlineOnlyFile
import com.drdisagree.teledrive.core.files.PartialDownload
import com.drdisagree.teledrive.core.files.SafePaths
import com.drdisagree.teledrive.core.media.ThumbnailStore
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramLimits
import com.drdisagree.teledrive.core.telegram.TelegramPacer
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.core.telegram.resolveStorageChat
import com.drdisagree.teledrive.data.local.dao.BackupDao
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.BackupRecordEntity
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.data.repository.FileBase
import com.drdisagree.teledrive.data.repository.FolderPathResolver
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.TransferStage
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FilterOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

/**
 * Pause and cancel are cooperative: the row is checked on each progress event and TDLib is stopped
 * by aborting collection.
 */
class TransferExecutor(
    private val messages: TransferErrorMessages,
    private val storagePaths: AppStoragePaths,
    private val telegramClient: TelegramClient,
    private val transferDao: TransferDao,
    private val fileDao: FileDao,
    private val backupDao: BackupDao,
    private val manifestCodec: ManifestCodec,
    private val folderPathResolver: FolderPathResolver,
    private val thumbnailStore: ThumbnailStore,
    private val streamCrypto: StreamCrypto,
    private val driveKeys: DriveKeys,
    private val downloadWriter: DownloadWriter,
    private val fileImporter: FileImporter,
    private val settingsRepository: SettingsRepository,
    private val filePartDao: FilePartDao,
    private val partUploader: PartUploader,
    private val partDownloader: PartDownloader,
    private val previewUploader: PreviewUploader,
    private val localCopyDeleter: LocalCopyDeleter,
    private val uploadVerifier: UploadVerifier,
    private val publishScheduler: PublishScheduler,
    private val pacer: TelegramPacer,
    private val uploadedCopy: UploadedCopy
) {

    private fun <T> Flow<T>.failWhenIdle(
        message: String,
        isHeld: () -> Boolean = { false }
    ): Flow<T> = failWhenIdle(STALL_TIMEOUT_MS.milliseconds, isHeld) {
        TelegramException(STALL_CODE, message)
    }

    suspend fun execute(transfer: TransferEntity): TransferOutcome {
        val outcome = try {
            when (transfer.type) {
                TransferType.UPLOAD, TransferType.BACKUP -> executeUpload(transfer)
                TransferType.DOWNLOAD,
                TransferType.RESTORE,
                TransferType.REPLACE -> executeDownload(transfer)
            }
        } catch (_: KeyUnavailableException) {
            TransferOutcome.Failed(messages.keyMissing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            SafeLog.w(TAG, "Transfer ${transfer.id} failed unexpectedly", e)
            rateLimitOf(e) ?: TransferOutcome.Failed(messages.unexpected)
        }

        return when {
            outcome !is TransferOutcome.Failed -> outcome
            sourceGone(transfer) -> TransferOutcome.SourceGone
            sourceOnlineOnly(transfer) -> outcome.copy(message = messages.sourceOnlineOnly)
            else -> outcome
        }
    }

    suspend fun discardScratch(fileId: String) {
        partUploader.deleteScratchParts(fileId)
    }

    private fun rateLimitOf(e: Throwable): TransferOutcome? =
        (e as? TelegramException)?.retryAfterSeconds?.let(TransferOutcome::RateLimited)

    private fun failureOf(e: TelegramException): TransferOutcome =
        rateLimitOf(e) ?: TransferOutcome.Failed(e.message)

    private suspend fun uploadFailure(fileId: String, e: TelegramException): TransferOutcome {
        val outcome = failureOf(e)
        fileDao.setBackupStateIfLocalOnly(
            fileId,
            if (outcome is TransferOutcome.RateLimited) BackupState.QUEUED else BackupState.FAILED
        )

        return outcome
    }

    private suspend fun sourceOnlineOnly(transfer: TransferEntity): Boolean {
        val localPath = uploadedFile(transfer)?.localPath ?: return false

        return withContext(Dispatchers.IO) { OnlineOnlyFile.isUnreadable(File(localPath)) }
    }

    private suspend fun uploadedFile(transfer: TransferEntity): FileEntity? {
        if (transfer.type != TransferType.UPLOAD && transfer.type != TransferType.BACKUP) return null

        return transfer.fileId?.let { fileDao.byId(it) }
    }

    private suspend fun sourceGone(transfer: TransferEntity): Boolean {
        val entity = uploadedFile(transfer) ?: return false
        val localPath = entity.localPath ?: return false
        return entity.messageId == null &&
                entity.remoteFileId == null &&
                MissingSourceCleaner.isGone(File(localPath))
    }

    private suspend fun finishWithoutSource(
        transfer: TransferEntity,
        entity: FileEntity
    ): TransferOutcome = if (uploadedCopy.isWhole(entity)) {
        finishUploaded(transfer, entity)
    } else {
        TransferOutcome.Failed(messages.noLocalCopy)
    }

    private suspend fun finishUploaded(
        transfer: TransferEntity,
        entity: FileEntity
    ): TransferOutcome {
        SafeLog.d(TAG, "${transfer.type} finished, the file is already in the drive")
        fileDao.setBackupState(entity.id, BackupState.BACKED_UP)
        transferDao.setCompleted(transfer.id, System.currentTimeMillis())

        return TransferOutcome.Completed
    }

    private suspend fun executeUpload(transfer: TransferEntity): TransferOutcome {
        val fileId = transfer.fileId
            ?: return TransferOutcome.Failed(messages.noFileReference)
        val entity = fileDao.byId(fileId)
            ?: return TransferOutcome.Failed(messages.fileRecordMissing)
        val localPath = entity.localPath
            ?: return finishWithoutSource(transfer, entity)
        val sourceFile = File(localPath)
        if (!sourceFile.exists()) return TransferOutcome.Failed(messages.localFileGone)

        if (transfer.type == TransferType.BACKUP && uploadedCopy.matches(entity, sourceFile)) {
            return finishUploaded(transfer, entity)
        }

        val prefs = settingsRepository.preferences.first()
        val chatId = transfer.chatId
            ?: entity.chatId
            ?: telegramClient.resolveStorageChat(prefs.storageChatId, driveKeys.access).also { resolved ->
                if (resolved != prefs.storageChatId) {
                    settingsRepository.update { it.copy(storageChatId = resolved) }
                }
            }

        val encrypt = driveKeys.shouldEncrypt(chatId)
        val uploadSize = sourceFile.length()
        val sizeChanged = entity.sizeBytes != uploadSize
        val previousIcon = entity.iconFileId
        val hashUpFront = uploadSize <= EAGER_HASH_LIMIT ||
                !splitsIntoParts(entity, sourceFile, encrypt)
        val contentHash = when {
            !hashUpFront -> entity.contentHash
            sizeChanged -> Hashing.sha256(sourceFile)
            else -> entity.contentHash ?: Hashing.sha256(sourceFile)
        }
        if (sizeChanged || (contentHash != null && contentHash != entity.contentHash)) {
            fileDao.upsert(entity.copy(sizeBytes = uploadSize, contentHash = contentHash))
        }

        val contentChanged = entity.messageId != null && (sizeChanged ||
                (contentHash != null && entity.contentHash != null && contentHash != entity.contentHash))
        val supersededMessageId = entity.messageId
            ?.takeIf { transfer.type != TransferType.BACKUP }
            ?.takeIf { entity.chatId == chatId && filePartDao.countOf(entity.id) == 0 }

        val rawIconPath = previewUploader.prepare(entity, contentChanged)
        val previewPath = if (encrypt) null else previewUploader.telegramThumbnail(entity.id)
        val preview = PendingPreview(
            entity = entity,
            chatId = chatId,
            encrypt = encrypt,
            thumbnailPath = rawIconPath,
            previousIcon = previousIcon,
            contentChanged = contentChanged,
            supersededMessageId = supersededMessageId
        )

        val manifest = RemoteFileManifest(
            fileId = entity.id,
            name = entity.name,
            folderPath = folderPathResolver.pathOf(entity.folderId),
            folderId = entity.folderId,
            mimeType = entity.mimeType,
            sizeBytes = uploadSize,
            contentHash = contentHash,
            hidden = entity.isHidden,
            archived = entity.isArchived,
            encrypted = encrypt,
            createdAt = entity.createdAt,
            modifiedAt = entity.modifiedAt,
            width = entity.width,
            height = entity.height,
            durationMs = entity.durationMs
        )
        val caption = manifestCodec.encode(manifest, encrypt, chatId)

        fileDao.setBackupState(entity.id, BackupState.UPLOADING)

        if (splitsIntoParts(entity, sourceFile, encrypt)) {
            return uploadInParts(
                transfer = transfer,
                entity = entity,
                sourceFile = sourceFile,
                localPath = localPath,
                chatId = chatId,
                manifest = manifest,
                encrypt = encrypt,
                contentHash = contentHash,
                supersededMessageId = supersededMessageId,
                previewPath = previewPath,
                preview = preview
            )
        }

        var stagingFile: File? = null
        val (uploadPath, uploadName) = if (encrypt) {
            val staging = SafePaths.child(stagingDir(), "${entity.id}.tde")
            val key = driveKeys.forEncryption(chatId)
            sourceFile.inputStream().use { input ->
                staging.outputStream().buffered().use { output ->
                    streamCrypto.encryptStream(key, input, output)
                }
            }
            stagingFile = staging
            staging.absolutePath to "${entity.id}.tde"
        } else {
            sourceFile.absolutePath to entity.name
        }

        val startedAt = System.currentTimeMillis()
        val ticker = ProgressTicker().apply { start(0, startedAt) }
        val progressLog = UploadProgressLog(transfer.transferredBytes, uploadSize)

        return try {
            var outcome: TransferOutcome =
                TransferOutcome.Failed(messages.uploadEnded)
            telegramClient.uploadDocument(
                chatId = chatId,
                localPath = uploadPath,
                fileName = uploadName,
                mimeType = if (encrypt) "application/octet-stream" else entity.mimeType,
                caption = caption,
                thumbnailPath = previewPath
            ).failWhenIdle(messages.uploadStalled) { pacer.floodWaitSeconds > 0 }.collect { event ->
                currentCoroutineContext().ensureActive()
                when (event) {
                    is TelegramUploadEvent.Started -> Unit
                    is TelegramUploadEvent.Progress -> {
                        progressLog.report(event.transferredBytes)

                        val now = System.currentTimeMillis()
                        ticker.tick(event.transferredBytes, now)?.let { speed ->
                            transferDao.updateProgress(
                                transfer.id, event.transferredBytes, speed, now
                            )
                        }
                        checkControl(transfer.id)
                    }

                    is TelegramUploadEvent.Completed -> {
                        val document = event.document
                        val check = if (encrypt) {
                            verifySealed(document, sourceFile, uploadSize, stagingFile)
                        } else {
                            UploadCheck.VERIFIED
                        }

                        if (check == UploadCheck.DAMAGED) {
                            runCatching {
                                telegramClient.deleteMessages(
                                    document.chatId,
                                    listOf(document.messageId)
                                )
                            }
                            outcome = TransferOutcome.Failed(messages.uploadDamaged, damaged = true)
                            return@collect
                        }

                        fileDao.setRemoteMapping(
                            id = entity.id,
                            chatId = document.chatId,
                            messageId = document.messageId,
                            remoteFileId = document.remoteFileId,
                            remoteUniqueId = document.uniqueFileId,
                            state = BackupState.BACKED_UP,
                            encrypted = encrypt
                        )
                        fileDao.setRemoteBase(entity.id, FileBase.of(manifest).toText())
                        publishChangesMadeDuringUpload(entity.id, manifest)

                        if (transfer.type == TransferType.BACKUP) {
                            backupDao.upsertRecord(
                                BackupRecordEntity(
                                    id = UUID.randomUUID().toString(),
                                    sourcePath = localPath,
                                    fileId = entity.id,
                                    sizeBytes = uploadSize,
                                    modifiedAt = sourceFile.lastModified(),
                                    contentHash = contentHash,
                                    backedUpAt = System.currentTimeMillis(),
                                    chatId = document.chatId
                                )
                            )
                        }

                        supersededMessageId
                            ?.takeIf { it != document.messageId }
                            ?.let { stale ->
                                runCatching {
                                    telegramClient.deleteMessages(chatId, listOf(stale))
                                }
                            }

                        finishPreview(preview, document.messageId)
                        if (check == UploadCheck.VERIFIED) {
                            releaseLocalCopy(transfer.type, entity, localPath, contentHash)
                        }

                        transferDao.setCompleted(transfer.id, System.currentTimeMillis())
                        outcome = TransferOutcome.Completed
                    }
                }
            }

            outcome
        } catch (e: TransferControlException) {
            fileDao.setBackupStateIfLocalOnly(
                entity.id,
                if (e.paused) BackupState.QUEUED else BackupState.NONE
            )
            if (e.paused) TransferOutcome.Paused else TransferOutcome.Canceled
        } catch (e: TelegramException) {
            uploadFailure(entity.id, e)
        } finally {
            stagingFile?.delete()
        }
    }

    private suspend fun publishChangesMadeDuringUpload(id: String, uploaded: RemoteFileManifest) {
        val current = fileDao.byId(id) ?: return
        if (FileBase.of(current) == FileBase.of(uploaded)) return

        fileDao.markPendingPublish(listOf(id))
        publishScheduler.kick()
    }

    private suspend fun finishPreview(preview: PendingPreview, messageId: Long?) {
        val oldMessageId = preview.entity.messageId
        val sameMessage = oldMessageId != null && oldMessageId == messageId
        if (sameMessage && !preview.contentChanged && preview.previousIcon != null) return

        val oldMessageKept = oldMessageId != null && !sameMessage &&
                preview.supersededMessageId == null

        withContext(NonCancellable) {
            previewUploader.attach(
                fileId = preview.entity.id,
                chatId = preview.chatId,
                encrypt = preview.encrypt,
                thumbnailPath = preview.thumbnailPath,
                replacedIcon = preview.previousIcon.takeUnless { oldMessageKept }
            )
        }
    }

    /**
     * A file already split stays split; the limit is checked against the sealed size, which grows
     * by a frame header per megabyte.
     */
    private suspend fun splitsIntoParts(
        entity: FileEntity,
        source: File,
        encrypt: Boolean
    ): Boolean {
        if (filePartDao.countOf(entity.id) > 0) return true

        val limit = runCatching { telegramClient.getLimits() }
            .getOrDefault(TelegramLimits.REGULAR)
            .maxFileBytes

        val plainSize = source.length()
        val uploadSize = if (encrypt) streamCrypto.storedSize(plainSize) else plainSize
        return FileParts.splits(uploadSize, limit)
    }

    private suspend fun uploadInParts(
        transfer: TransferEntity,
        entity: FileEntity,
        sourceFile: File,
        localPath: String,
        chatId: Long,
        manifest: RemoteFileManifest,
        encrypt: Boolean,
        contentHash: String?,
        supersededMessageId: Long?,
        previewPath: String?,
        preview: PendingPreview
    ): TransferOutcome {
        val ticker = ProgressTicker().apply { start(0, System.currentTimeMillis()) }
        var outcome: TransferOutcome =
            TransferOutcome.Failed(messages.uploadEnded)

        return try {
            partUploader.upload(entity, sourceFile, chatId, manifest, encrypt, previewPath)
                .collect { event ->
                    currentCoroutineContext().ensureActive()
                    when (event) {
                        is PartUploadEvent.Progress -> {
                            val now = System.currentTimeMillis()
                            ticker.tick(event.transferredBytes, now)?.let { speed ->
                                transferDao.updateProgress(
                                    transfer.id, event.transferredBytes, speed, now
                                )
                            }
                            checkControl(transfer.id)
                        }

                        is PartUploadEvent.Sealing -> {
                            transferDao.setStage(
                                transfer.id,
                                TransferStage.SEALING,
                                System.currentTimeMillis()
                            )
                            checkControl(transfer.id)
                        }

                        is PartUploadEvent.PartDone -> {
                            transferDao.setStage(transfer.id, null, System.currentTimeMillis())
                            checkControl(transfer.id)
                        }

                        is PartUploadEvent.Completed -> {
                            val check = piecesOf(event.parts)
                                ?.let { uploadVerifier.verify(sourceFile, it, encrypt) }
                                ?: UploadCheck.UNVERIFIED
                            if (check == UploadCheck.DAMAGED) {
                                partUploader.discardParts(entity.id)
                                outcome = TransferOutcome.Failed(
                                    messages.uploadDamaged,
                                    damaged = true
                                )
                                return@collect
                            }

                            val first = event.parts.firstOrNull()
                                ?: error("Upload finished with no parts")
                            event.contentHash
                                ?.takeIf { it != entity.contentHash }
                                ?.let { fileDao.setContentHash(entity.id, it) }
                            fileDao.setPartCount(entity.id, event.parts.size)
                            fileDao.setRemoteMapping(
                                id = entity.id,
                                chatId = first.chatId,
                                messageId = first.messageId,
                                remoteFileId = first.remoteFileId,
                                remoteUniqueId = first.remoteUniqueId,
                                state = BackupState.BACKED_UP,
                                encrypted = encrypt
                            )
                            fileDao.setRemoteBase(entity.id, FileBase.of(manifest).toText())
                            publishChangesMadeDuringUpload(entity.id, manifest)
                            if (transfer.type == TransferType.BACKUP) {
                                backupDao.upsertRecord(
                                    BackupRecordEntity(
                                        id = UUID.randomUUID().toString(),
                                        sourcePath = localPath,
                                        fileId = entity.id,
                                        sizeBytes = manifest.sizeBytes,
                                        modifiedAt = sourceFile.lastModified(),
                                        contentHash = event.contentHash ?: contentHash,
                                        backedUpAt = System.currentTimeMillis(),
                                        chatId = first.chatId
                                    )
                                )
                            }

                            supersededMessageId?.let { stale ->
                                runCatching {
                                    telegramClient.deleteMessages(chatId, listOf(stale))
                                }
                            }

                            finishPreview(preview, first.messageId)
                            if (check == UploadCheck.VERIFIED) {
                                releaseLocalCopy(transfer.type, entity, localPath, contentHash)
                            }

                            transferDao.setCompleted(transfer.id, System.currentTimeMillis())
                            outcome = TransferOutcome.Completed
                        }
                    }
                }

            outcome
        } catch (e: TransferControlException) {
            fileDao.setBackupStateIfLocalOnly(
                entity.id,
                if (e.paused) BackupState.QUEUED else BackupState.NONE
            )
            if (!e.paused && fileDao.byId(entity.id)?.messageId == null) {
                partUploader.discardParts(entity.id)
            }
            if (e.paused) TransferOutcome.Paused else TransferOutcome.Canceled
        } catch (e: TelegramException) {
            uploadFailure(entity.id, e)
        }
    }

    private suspend fun executeDownload(transfer: TransferEntity): TransferOutcome {
        val fileId = transfer.fileId
            ?: return TransferOutcome.Failed(messages.noFileReference)
        val entity = fileDao.byId(fileId)
            ?: return TransferOutcome.Failed(messages.fileRecordMissing)

        val onDevice = entity.localPath?.let { File(it).isFile } == true
        if (transfer.localPath == null && !onDevice) {
            reuseExistingCopy(transfer, entity)?.let { return it }
        }

        val earlierCopy = earlierDownloadCopy(transfer, entity)

        if (filePartDao.countOf(entity.id) > 1) return downloadInParts(transfer, entity, earlierCopy)

        val remoteFileId = entity.remoteFileId
            ?: return TransferOutcome.Failed(messages.noRemoteCopy)

        val startedAt = System.currentTimeMillis()
        val ticker = ProgressTicker().apply { start(0, startedAt) }

        return try {
            var outcome: TransferOutcome =
                TransferOutcome.Failed(messages.downloadEnded)
            telegramClient.downloadDocument(remoteFileId)
                .failWhenIdle(messages.downloadStalled)
                .collect { event ->
                    currentCoroutineContext().ensureActive()
                    when (event) {
                        is TelegramDownloadEvent.Progress -> {
                            val now = System.currentTimeMillis()
                            ticker.tick(event.transferredBytes, now)?.let { speed ->
                                transferDao.updateProgress(
                                    transfer.id, event.transferredBytes, speed, now
                                )
                            }
                            checkControl(transfer.id)
                        }

                        is TelegramDownloadEvent.Completed -> {
                            outcome = finalizeDownload(
                                transfer, entity.id, event.localPath, earlierCopy
                            )
                            if (outcome == TransferOutcome.Completed) {
                                runCatching { telegramClient.deleteLocalCopy(remoteFileId) }
                            }
                        }
                    }
                }

            outcome
        } catch (e: TransferControlException) {
            if (e.paused) TransferOutcome.Paused else TransferOutcome.Canceled
        } catch (e: TelegramException) {
            failureOf(e)
        }
    }

    private suspend fun downloadInParts(
        transfer: TransferEntity,
        entity: FileEntity,
        earlierCopy: String?
    ): TransferOutcome {
        val folderPath = downloadFolderOf(entity)
        val target = downloadWriter.openPartial(
            fileName = entity.name,
            mimeType = entity.mimeType,
            folderPath = folderPath,
            token = transfer.localPath
        ) ?: return TransferOutcome.Failed(messages.saveFailed)
        transferDao.setLocalPath(transfer.id, target.token)

        val needed = entity.sizeBytes - target.length()
        val free = downloadWriter.freeBytes(folderPath)
        if (free != null && free < needed + SPACE_MARGIN_BYTES) {
            return TransferOutcome.Failed(messages.destinationFull(needed))
        }
        val cacheNeeded = FileParts.PART_SIZE + SPACE_MARGIN_BYTES
        if (storagePaths.filesDir.usableSpace in 1 until cacheNeeded) {
            return TransferOutcome.Failed(messages.cacheFull(cacheNeeded))
        }

        val ticker = ProgressTicker().apply { start(0, System.currentTimeMillis()) }
        var outcome: TransferOutcome =
            TransferOutcome.Failed(messages.downloadEnded)

        return try {
            partDownloader.download(entity.id, entity.isEncrypted, target)
                .failWhenIdle(messages.downloadStalled)
                .collect { event ->
                    currentCoroutineContext().ensureActive()
                    when (event) {
                        is PartDownloadEvent.Progress -> {
                            val now = System.currentTimeMillis()
                            transferDao.setStage(transfer.id, null, now)
                            ticker.tick(event.transferredBytes, now)?.let { speed ->
                                transferDao.updateProgress(
                                    transfer.id, event.transferredBytes, speed, now
                                )
                            }
                            checkControl(transfer.id)
                        }

                        is PartDownloadEvent.Joining -> {
                            transferDao.setStage(
                                transfer.id,
                                TransferStage.JOINING,
                                System.currentTimeMillis()
                            )
                            checkControl(transfer.id)
                        }

                        is PartDownloadEvent.Completed -> {
                            outcome = finishParts(transfer, entity, target, earlierCopy)
                        }
                    }
                }

            outcome
        } catch (e: TransferControlException) {
            if (!e.paused) {
                target.discard()
                transferDao.setLocalPath(transfer.id, null)
            }
            if (e.paused) TransferOutcome.Paused else TransferOutcome.Canceled
        } catch (e: TelegramException) {
            failureOf(e)
        }
    }

    private suspend fun downloadFolderOf(entity: FileEntity): String? =
        if (settingsRepository.preferences.first().keepFolderStructure) {
            folderPathResolver.pathOf(entity.folderId)
        } else {
            null
        }

    private suspend fun reuseExistingCopy(
        transfer: TransferEntity,
        entity: FileEntity
    ): TransferOutcome? {
        val contentHash = entity.contentHash ?: return null
        val folderPath = downloadFolderOf(entity)
        val existing = withContext(Dispatchers.IO) {
            downloadWriter.findCopy(entity.name, folderPath, entity.sizeBytes, contentHash)
        } ?: return null

        fileDao.setLocalPath(entity.id, existing)
        transferDao.setCompleted(transfer.id, System.currentTimeMillis())
        return TransferOutcome.Completed
    }

    private suspend fun earlierDownloadCopy(
        transfer: TransferEntity,
        entity: FileEntity
    ): String? {
        val previousPath = entity.localPath
        val contentHash = entity.contentHash
        val root = if (transfer.type == TransferType.REPLACE) {
            downloadWriter.downloadRoot()
        } else {
            null
        }
        return when {
            root == null || previousPath == null -> null
            contentHash == null || FileCopyReplacer.isInside(root, previousPath) -> null
            else -> {
                val folderPath = downloadFolderOf(entity)
                withContext(Dispatchers.IO) {
                    downloadWriter.findCopy(entity.name, folderPath, entity.sizeBytes, contentHash)
                }
            }
        }
    }

    private suspend fun resolveLinkedPath(
        transfer: TransferEntity,
        entity: FileEntity,
        savedPath: String,
        earlierCopy: String?
    ): String {
        val previousPath = entity.localPath
        val root = downloadWriter.downloadRoot()
        if (previousPath == null || root == null) return savedPath

        return withContext(Dispatchers.IO) {
            val isInside = FileCopyReplacer.isInside(root, previousPath)
            when {
                isInside && transfer.type == TransferType.REPLACE ->
                    FileCopyReplacer.replace(root, previousPath, savedPath, entity.name)
                isInside -> savedPath
                else -> {
                    val destination = earlierCopy?.let {
                        FileCopyReplacer.replace(root, it, savedPath, entity.name)
                    } ?: savedPath
                    previousPath.takeIf { File(it).isFile } ?: destination
                }
            }
        }
    }

    private suspend fun finishParts(
        transfer: TransferEntity,
        entity: FileEntity,
        target: PartialDownload,
        earlierCopy: String?
    ): TransferOutcome {
        transferDao.setStage(transfer.id, TransferStage.VERIFYING, System.currentTimeMillis())
        val intact = withContext(Dispatchers.IO) {
            target.length() == entity.sizeBytes && (
                    entity.contentHash == null ||
                            Hashing.sha256(target.read()) == entity.contentHash
                    )
        }
        transferDao.setStage(transfer.id, null, System.currentTimeMillis())

        if (!intact) {
            target.discard()
            transferDao.setLocalPath(transfer.id, null)
            return TransferOutcome.Failed(messages.verifyFailed)
        }

        val savedPath = target.finish() ?: return TransferOutcome.Failed(messages.saveFailed)
        transferDao.setLocalPath(transfer.id, null)
        fileDao.setLocalPath(
            entity.id,
            resolveLinkedPath(transfer, entity, savedPath, earlierCopy)
        )
        transferDao.setCompleted(transfer.id, System.currentTimeMillis())
        return TransferOutcome.Completed
    }

    private suspend fun finalizeDownload(
        transfer: TransferEntity,
        fileId: String,
        tdlibPath: String,
        earlierCopy: String?,
        alreadyPlain: Boolean = false
    ): TransferOutcome {
        val entity = fileDao.byId(fileId)
            ?: return TransferOutcome.Failed(messages.fileRecordMissing)
        val source = File(tdlibPath)
        if (!source.exists()) return TransferOutcome.Failed(messages.downloadedMissing)

        val key = if (entity.isEncrypted && !alreadyPlain) {
            driveKeys.get(entity.chatId)
                ?: return TransferOutcome.Failed(messages.keyMissing)
        } else {
            null
        }

        val digest = entity.contentHash?.let { MessageDigest.getInstance("SHA-256") }
        var writtenBytes = 0L
        var verificationFailed = false

        val folderPath = downloadFolderOf(entity)
        val savedPath = downloadWriter.write(
            fileName = entity.name,
            mimeType = entity.mimeType,
            folderPath = folderPath
        ) { output ->
            val tracked = object : FilterOutputStream(output) {
                override fun write(b: Int) {
                    out.write(b)
                    digest?.update(b.toByte())
                    writtenBytes++
                }

                override fun write(b: ByteArray, off: Int, len: Int) {
                    out.write(b, off, len)
                    if (len > 0) {
                        digest?.update(b, off, len)
                        writtenBytes += len
                    }
                }
            }

            source.inputStream().buffered().use { input ->
                if (key != null) {
                    streamCrypto.decryptStream(key, input, tracked)
                } else {
                    input.copyTo(tracked)
                }
            }

            tracked.flush()

            val sizeMismatch = entity.sizeBytes > 0 && writtenBytes != entity.sizeBytes
            val hashMismatch = digest != null && !digest.digest()
                .joinToString("") { "%02x".format(it) }
                .equals(entity.contentHash, ignoreCase = true)
            if (sizeMismatch || hashMismatch) {
                verificationFailed = true
                error("Downloaded content does not match")
            }
        } ?: return TransferOutcome.Failed(
            when {
                verificationFailed -> messages.verifyFailed
                entity.isEncrypted -> messages.decryptionFailed
                else -> messages.saveFailed
            }
        )

        fileDao.setLocalPath(
            fileId,
            resolveLinkedPath(transfer, entity, savedPath, earlierCopy)
        )
        transferDao.setCompleted(transfer.id, System.currentTimeMillis())
        return TransferOutcome.Completed
    }

    /**
     * The user's own file only goes when the setting asks, it is not kept offline, and it still
     * hashes to what was uploaded.
     */
    private suspend fun releaseLocalCopy(
        type: TransferType,
        entity: FileEntity,
        localPath: String,
        contentHash: String?
    ) {
        if (fileImporter.isStaged(localPath)) {
            File(localPath).delete()
            fileDao.setLocalPath(entity.id, null)
            return
        }

        if (type != TransferType.BACKUP) return
        if (!settingsRepository.preferences.first().deleteAfterUpload) return
        if (fileDao.isKeptOffline(entity.id)) return

        val source = File(localPath)
        if (!source.isFile || source.length() != entity.sizeBytes) return
        if (source.length() <= EAGER_HASH_LIMIT &&
            (contentHash == null || Hashing.sha256(source) != contentHash)
        ) {
            return
        }

        val cleanup = localCopyDeleter.delete(listOf(localPath))
        if (cleanup.deletedCount > 0) fileDao.setLocalPath(entity.id, null)
    }

    private suspend fun verifySealed(
        document: RemoteDocument,
        source: File,
        plainSize: Long,
        staging: File?
    ): UploadCheck {
        val storedSize = staging?.length() ?: return UploadCheck.UNVERIFIED
        staging.delete()
        val piece = UploadedPiece(document.chatId, document.messageId, 0, plainSize, storedSize)
        return uploadVerifier.verify(source, listOf(piece), encrypted = true)
    }

    private fun piecesOf(parts: List<FilePartEntity>): List<UploadedPiece>? = parts.map { part ->
        UploadedPiece(
            chatId = part.chatId ?: return null,
            messageId = part.messageId ?: return null,
            plainOffset = part.plainOffset,
            plainSize = part.plainSize,
            storedSize = part.storedSize
        )
    }

    private suspend fun checkControl(transferId: String) {
        when (transferDao.byId(transferId)?.state) {
            TransferState.PAUSED, TransferState.QUEUED -> throw TransferControlException(paused = true)
            TransferState.CANCELLED -> throw TransferControlException(paused = false)
            else -> Unit
        }
    }

    private fun stagingDir(): File =
        File(storagePaths.cacheDir, "staging").apply { mkdirs() }

    companion object {
        private const val TAG = "TransferExecutor"
        private const val EAGER_HASH_LIMIT = 512L * 1024 * 1024
        private const val SPACE_MARGIN_BYTES = 256L * 1024 * 1024
        private const val STALL_TIMEOUT_MS = 180_000L
        private const val STALL_CODE = 408
    }
}
