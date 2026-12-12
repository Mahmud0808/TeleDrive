package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DriveFolderMapper
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.MediaMetadataExtractor
import com.drdisagree.teledrive.core.transfer.BackupSessionTracker
import com.drdisagree.teledrive.data.local.dao.BackupDao
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.BackupRecordEntity
import com.drdisagree.teledrive.data.local.entity.BackupSessionEntity
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.mapper.toDomain
import com.drdisagree.teledrive.domain.model.BackupDecision
import com.drdisagree.teledrive.domain.model.BackupSession
import com.drdisagree.teledrive.domain.model.BackupSessionStatus
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.ExclusionType
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.IgnoredFile
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.IgnoreRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.usecase.DecideBackupActionUseCase
import com.drdisagree.teledrive.domain.usecase.ExclusionCandidate
import com.drdisagree.teledrive.domain.usecase.ExistingBackupRecord
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class BackupRepositoryImpl(
    private val backupDao: BackupDao,
    private val fileDao: FileDao,
    private val transferDao: TransferDao,
    private val transferRepository: TransferRepositoryImpl,
    private val backupSessionTracker: BackupSessionTracker,
    private val exclusionRepository: ExclusionRepository,
    private val ignoreRepository: IgnoreRepository,
    private val settingsRepository: SettingsRepository,
    private val decideBackupAction: DecideBackupActionUseCase,
    private val mediaMetadataExtractor: MediaMetadataExtractor,
    private val folderPathResolver: FolderPathResolver,
    private val fileRepository: FileRepository,
    private val channelRepository: ChannelRepository,
    private val storagePaths: AppStoragePaths,
    private val dispatchers: DispatcherProvider
) : BackupRepository {

    private val scanLock = Mutex()

    override fun observeActiveSession(): Flow<BackupSession?> =
        backupDao.observeActiveSession().map { it?.toDomain() }

    override fun observeLastBackupAt(): Flow<Long?> = backupDao.observeLastBackupAt()

    override suspend fun startBackup(trigger: BackupTrigger): AppResult<String?> =
        withContext(dispatchers.io) { scanLock.withLock { runBackup(trigger) } }

    override suspend fun restoreIgnoredFiles() {
        withContext(dispatchers.io) {
            scanLock.withLock {
                runCatching {
                    val chatId = settingsRepository.preferences.first().storageChatId
                    restoreIgnoredRows(ignoreRepository.snapshot(), emptyList(), chatId)
                }.onFailure { SafeLog.w(TAG, "Could not restore ignored files: ${it.message}") }
            }
        }
    }

    /**
     * Older builds deleted the local-only row of a file once it was ignored (its cancelled upload
     * was cleaned up with it), so the file vanished from its folder. This puts those rows back,
     * without queueing anything: the file shows in its folder with the "ignored" marker again.
     *
     * Sources are the exact paths stored in the ignore list plus any scanned file that matches an
     * entry. Copies removed by the duplicate cleanup (path-only entries) stay gone, and nothing is
     * added when the file already has a row or a cloud copy.
     */
    private suspend fun restoreIgnoredRows(
        ignored: List<IgnoredFile>,
        scannedMatches: List<File>,
        chatId: Long?
    ) {
        val regular = ignored.filter { !it.isPathOnly }
        if (regular.isEmpty()) return
        val pathOnly = ignored.filter { it.isPathOnly }
        val files = LinkedHashMap<String, File>()
        regular.mapNotNull { it.path }.forEach { path ->
            val file = File(path)
            if (file.isFile && file.length() > 0) files[file.absolutePath] = file
        }
        scannedMatches.forEach { files[it.absolutePath] = it }
        var restored = 0
        for (file in files.values) {
            val path = file.absolutePath
            if (pathOnly.any { it.matches(path, file.name, file.length()) }) continue
            if (regular.none { it.matches(path, file.name, file.length()) }) continue
            if (fileDao.byLocalPath(path, chatId) != null) continue
            if (fileDao.unlinkedRemoteMatches(file.name, file.length(), chatId).isNotEmpty()) continue
            insertLocalOnlyRow(file, backupFolderIdFor(file, chatId), chatId)
            restored++
        }
        if (restored > 0) SafeLog.d(TAG, "Restored $restored ignored file(s) to their folders")
    }

    private suspend fun insertLocalOnlyRow(source: File, folderId: String?, chatId: Long?) {
        val mime = MimeTypes.fromFileName(source.name)
        val media = mediaMetadataExtractor.extract(source, mime)
        val now = System.currentTimeMillis()
        fileDao.upsert(
            FileEntity(
                id = UUID.randomUUID().toString(),
                chatId = chatId,
                folderId = folderId,
                name = fileDao.freeNameIn(folderId, source.name),
                sizeBytes = source.length(),
                mimeType = mime,
                category = FileCategory.fromMimeType(mime),
                localPath = source.absolutePath,
                contentHash = null,
                messageId = null,
                remoteFileId = null,
                remoteUniqueId = null,
                backupState = BackupState.NONE,
                width = media.width,
                height = media.height,
                durationMs = media.durationMs,
                createdAt = media.capturedAt ?: source.lastModified().takeIf { it > 0 } ?: now,
                modifiedAt = source.lastModified().takeIf { it > 0 } ?: now,
                addedAt = now
            )
        )
    }

    private suspend fun runBackup(trigger: BackupTrigger): AppResult<String?> {
        if (backupDao.activeSession() != null) {
            return AppResult.Failure(AppError.BackupAlreadyRunning)
        }

        val prefs = settingsRepository.preferences.first()
        val activeChatId = prefs.storageChatId
        val folders = if (activeChatId != null) {
            channelRepository.activeBackupFolders(activeChatId)
        } else {
            emptySet()
        }
        if (folders.isEmpty()) {
            return AppResult.Failure(
                AppError.UnsupportedOperation(
                    "No backup folders selected. Pick folders in Settings, " +
                            "or upload files from Files."
                )
            )
        }

        backupDao.deleteOrphanedRecords()
        val exclusions = exclusionRepository.getEnabled()
        // A fresh login or another device may have ignored files since the last look.
        ignoreRepository.refreshFromCloud()
        val ignored = ignoreRepository.snapshot()
        val maxSizeBytes = prefs.backupMaxFileSizeMb.toLong() * 1024 * 1024
        val skipHidden = exclusions.any { it.type == ExclusionType.HIDDEN }
        val candidates = mutableListOf<File>()
        var unreadable = 0
        for (folderPath in folders) {
            val root = File(folderPath)
            if (!root.exists()) continue
            if (root.listFiles() == null) {
                unreadable++
                SafeLog.w(TAG, "Backup folder cannot be read: $folderPath")
                continue
            }
            root.walkTopDown()
                .onEnter { dir -> dir == root || !skipHidden || !isHiddenName(dir) }
                .filter { it.isFile && it.length() > 0 }
                .forEach { candidates.add(it) }
        }

        if (candidates.isEmpty() && (unreadable > 0 || storageUnreadable())) {
            return AppResult.Failure(AppError.BackupFoldersUnreadable)
        }

        var totalBytes = 0L
        var skipped = 0
        val reasons = mutableMapOf<BackupDecision, Int>()
        val toBackup = mutableListOf<File>()
        val ignoredCandidates = mutableListOf<File>()
        for (candidate in candidates) {
            if (ignored.any { it.matches(candidate.absolutePath, candidate.name, candidate.length()) }) {
                ignoredCandidates.add(candidate)
                skipped++
                reasons[BackupDecision.SKIP_IGNORED] =
                    (reasons[BackupDecision.SKIP_IGNORED] ?: 0) + 1
                continue
            }
            if (backupDao.recordByPath(candidate.absolutePath, activeChatId) == null &&
                (adoptLinkedUpload(candidate, activeChatId) ||
                        reviveTrashedUpload(candidate, activeChatId) ||
                        adoptUploadedCopy(candidate, activeChatId))
            ) {
                skipped++
                continue
            }
            val record = backupDao.recordByPath(candidate.absolutePath, activeChatId)
            val mime = MimeTypes.fromFileName(candidate.name)
            val decision = decideBackupAction(
                candidate = ExclusionCandidate(
                    absolutePath = candidate.absolutePath,
                    sizeBytes = candidate.length(),
                    mimeType = mime,
                    isHidden = candidate.name.startsWith('.')
                ),
                modifiedAt = candidate.lastModified(),
                existingRecord = record?.let {
                    ExistingBackupRecord(
                        it.sizeBytes, it.modifiedAt, it.contentHash
                    )
                },
                exclusions = exclusions,
                maxFileSizeBytes = maxSizeBytes,
                contentHashProvider = { Hashing.sha256(candidate) }
            )
            if (decision == BackupDecision.BACKUP) {
                toBackup.add(candidate)
                totalBytes += candidate.length()
            } else {
                skipped++
                reasons[decision] = (reasons[decision] ?: 0) + 1
            }
        }

        runCatching { restoreIgnoredRows(ignored, ignoredCandidates, activeChatId) }
            .onFailure { SafeLog.w(TAG, "Could not restore ignored files: ${it.message}") }

        if (toBackup.isEmpty()) {
            SafeLog.d(
                TAG,
                "Backup scan: nothing to do, $skipped of ${candidates.size} skipped, " +
                        "reasons=$reasons"
            )
            return AppResult.Success(null)
        }

        val session = BackupSessionEntity(
            id = UUID.randomUUID().toString(),
            trigger = trigger,
            status = BackupSessionStatus.RUNNING,
            totalFiles = toBackup.size,
            skippedFiles = skipped,
            totalBytes = totalBytes,
            startedAt = System.currentTimeMillis()
        )
        backupDao.upsertSession(session)

        for (batch in toBackup.chunked(ENQUEUE_BATCH)) {
            val fileIds = batch.map {
                registerFile(it, backupFolderIdFor(it, activeChatId), activeChatId)
            }
            transferRepository.enqueueBackupBatch(fileIds, session.id)
        }
        backupSessionTracker.refresh(session.id)
        if (backupDao.sessionById(session.id)?.status == BackupSessionStatus.CANCELLED) {
            return AppResult.Success(null)
        }
        return AppResult.Success(session.id)
    }

    /**
     * A file uploaded by hand already has a remote mapping, so adding its folder to backup claims
     * it instead.
     */
    private suspend fun adoptLinkedUpload(candidate: File, chatId: Long?): Boolean {
        val existing = fileDao.byLocalPath(candidate.absolutePath, chatId) ?: return false
        if (existing.messageId == null || existing.backupState != BackupState.BACKED_UP) {
            return false
        }
        recordBackedUp(candidate, existing.id, existing.contentHash, chatId)
        SafeLog.d(TAG, "Claimed a manual upload already stored at this path")
        return true
    }

    /** A file trashed in the app but still on disk is restored instead of uploaded again. */
    private suspend fun reviveTrashedUpload(candidate: File, chatId: Long?): Boolean {
        val revived = fileRepository.reviveTrashedCopy(candidate.absolutePath) {
            backupFolderIdFor(candidate, chatId)
        } ?: return false
        if (!revived.hasRemoteCopy) return false
        recordBackedUp(candidate, revived.id, revived.contentHash, chatId)
        SafeLog.d(TAG, "Restored a trashed file instead of uploading a copy")
        return true
    }

    /**
     * After a reinstall uploaded files have no local path; matching the identical file avoids a
     * second upload.
     */
    private suspend fun adoptUploadedCopy(candidate: File, chatId: Long?): Boolean {
        val matches = fileDao.unlinkedRemoteMatches(candidate.name, candidate.length(), chatId)
        if (matches.isEmpty()) return false

        val localHash = Hashing.sha256(candidate)
        val match = matches.firstOrNull { it.contentHash != null && it.contentHash == localHash }
            ?: matches.singleOrNull()?.takeIf { it.contentHash == null }
            ?: return false

        fileDao.setLocalPath(match.id, candidate.absolutePath)
        recordBackedUp(candidate, match.id, localHash, chatId)
        SafeLog.d(TAG, "Linked an existing upload to its local copy")
        return true
    }

    private suspend fun recordBackedUp(
        candidate: File,
        fileId: String,
        contentHash: String?,
        chatId: Long?
    ) {
        backupDao.upsertRecord(
            BackupRecordEntity(
                id = UUID.randomUUID().toString(),
                sourcePath = candidate.absolutePath,
                fileId = fileId,
                sizeBytes = candidate.length(),
                modifiedAt = candidate.lastModified(),
                contentHash = contentHash,
                backedUpAt = System.currentTimeMillis(),
                chatId = chatId
            )
        )
    }

    /** Backed-up files share the drive tree with manual uploads instead of a separate silo. */
    private suspend fun backupFolderIdFor(source: File, chatId: Long?): String? {
        val parent = source.parentFile?.absolutePath ?: return null
        val relative = relativeToStorageRoot(parent)
        return if (relative.isEmpty()) {
            null
        } else {
            folderPathResolver.resolveOrCreate(relative, chatId = chatId)
        }
    }

    private fun relativeToStorageRoot(absolutePath: String): String =
        DriveFolderMapper.relativeFolder(
            absolutePath,
            storagePaths.externalStorageRoot?.absolutePath
        )

    /**
     * Refreshes size, timestamp and hash first, or the backup record is stale and every later scan
     * uploads again.
     */
    private suspend fun registerFile(
        source: File,
        folderId: String?,
        chatId: Long?
    ): String {
        val linked = fileDao.byLocalPath(source.absolutePath, chatId)
        if (linked?.messageId != null) fileDao.setLocalPath(linked.id, null)
        linked?.takeIf { it.messageId == null }?.let { existing ->
            val changed = existing.sizeBytes != source.length() ||
                    existing.modifiedAt != source.lastModified()
            if (changed) {
                val media = mediaMetadataExtractor.extract(
                    source, MimeTypes.fromFileName(source.name)
                )
                fileDao.upsert(
                    existing.copy(
                        sizeBytes = source.length(),
                        modifiedAt = source.lastModified()
                            .takeIf { it > 0 } ?: existing.modifiedAt,
                        contentHash = null,
                        width = media.width,
                        height = media.height,
                        durationMs = media.durationMs
                    )
                )
            }
            return existing.id
        }

        val mime = MimeTypes.fromFileName(source.name)
        val media = mediaMetadataExtractor.extract(source, mime)
        val now = System.currentTimeMillis()
        val entity = FileEntity(
            id = UUID.randomUUID().toString(),
            chatId = chatId,
            folderId = folderId,
            name = fileDao.freeNameIn(folderId, source.name),
            sizeBytes = source.length(),
            mimeType = mime,
            category = FileCategory.fromMimeType(mime),
            localPath = source.absolutePath,
            contentHash = null,
            messageId = null,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = BackupState.QUEUED,
            width = media.width,
            height = media.height,
            durationMs = media.durationMs,
            createdAt = media.capturedAt ?: source.lastModified().takeIf { it > 0 } ?: now,
            modifiedAt = source.lastModified().takeIf { it > 0 } ?: now,
            addedAt = now
        )
        fileDao.upsert(entity)
        return entity.id
    }

    override suspend fun pauseBackup(sessionId: String) {
        setTransfers(sessionId, from = TransferState.QUEUED, to = TransferState.PAUSED)
        setTransfers(sessionId, from = TransferState.RUNNING, to = TransferState.PAUSED)
        backupDao.setSessionStatus(sessionId, BackupSessionStatus.PAUSED, null)
    }

    override suspend fun resumeBackup(sessionId: String) {
        setTransfers(sessionId, from = TransferState.PAUSED, to = TransferState.QUEUED)
        backupDao.setSessionStatus(sessionId, BackupSessionStatus.RUNNING, null)
        transferRepository.recoverOrphanedTransfers()
    }

    override suspend fun cancelBackup(sessionId: String) {
        for (transfer in transferDao.bySession(sessionId)) {
            if (!transfer.state.isTerminal) {
                cancelTransfer(transfer)
            }
        }
        fileDao.deleteCancelledBackupEntries()
        backupDao.setSessionStatus(
            sessionId,
            BackupSessionStatus.CANCELLED,
            System.currentTimeMillis()
        )
    }

    override suspend fun syncActiveSessionWithSelection() {
        val session = backupDao.activeSession() ?: return
        val folders = settingsRepository.preferences.first().storageChatId
            ?.let { channelRepository.activeBackupFolders(it) }
            .orEmpty()
        var dropped = 0
        for (transfer in transferDao.bySession(session.id)) {
            if (transfer.state.isTerminal) continue
            val sourcePath = transfer.fileId?.let { fileDao.byId(it)?.localPath } ?: continue
            if (folders.none { isInsideFolder(sourcePath, it) }) {
                cancelTransfer(transfer)
                dropped++
            }
        }
        if (dropped > 0) {
            fileDao.deleteCancelledBackupEntries()
            backupSessionTracker.refresh(session.id)
        }
    }

    private suspend fun cancelTransfer(transfer: TransferEntity) {
        transferDao.setState(transfer.id, TransferState.CANCELLED, System.currentTimeMillis())
        transfer.fileId?.let { fileDao.setBackupStateIfLocalOnly(it, BackupState.NONE) }
    }

    private fun isInsideFolder(path: String, folder: String): Boolean =
        DriveFolderMapper.isInside(path, folder)

    override suspend fun refreshActiveSession() {
        backupDao.activeSession()?.let { backupSessionTracker.refresh(it.id) }
    }

    private suspend fun setTransfers(sessionId: String, from: TransferState, to: TransferState) {
        for (transfer in transferDao.bySession(sessionId)) {
            if (transfer.state == from) {
                transferDao.setState(transfer.id, to, System.currentTimeMillis())
            }
        }
    }

    /**
     * A marker like .nomedia says how a gallery indexes a folder, not whether its contents matter,
     * so only the item itself is hidden.
     */
    private fun isHiddenName(file: File): Boolean = file.name.startsWith('.')

    private fun storageUnreadable(): Boolean {
        val root = storagePaths.externalStorageRoot ?: return false
        return root.exists() && root.listFiles() == null
    }

    companion object {
        private const val TAG = "BackupRepository"
        private const val ENQUEUE_BATCH = 500
    }
}
