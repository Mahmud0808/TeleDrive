package com.drdisagree.teledrive.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.files.FileImporter
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.files.LocalCleanup
import com.drdisagree.teledrive.core.files.LocalCopyDeleter
import com.drdisagree.teledrive.core.files.Markdown
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.files.NoteStore
import com.drdisagree.teledrive.core.media.MediaMetadataExtractor
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.FileQueryBuilder
import com.drdisagree.teledrive.data.local.OffsetRefreshPagingSource
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.dao.FolderWithCount
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.data.local.entity.FolderBackupCount
import com.drdisagree.teledrive.data.mapper.toDomain
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.model.DuplicateGroup
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.GalleryDay
import com.drdisagree.teledrive.domain.model.GalleryEntry
import com.drdisagree.teledrive.domain.model.LinkMetadata
import com.drdisagree.teledrive.domain.model.MediaAlbum
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.model.StorageSlice
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.usecase.FolderCycleCheck
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class FileRepositoryImpl(
    private val fileDao: FileDao,
    private val filePartDao: FilePartDao,
    private val folderDao: FolderDao,
    private val publishScheduler: PublishScheduler,
    private val localCopyDeleter: LocalCopyDeleter,
    private val telegramClient: TelegramClient,
    private val manifestCodec: ManifestCodec,
    private val folderPathResolver: FolderPathResolver,
    private val activeChannel: ActiveChannel,
    private val noteStore: NoteStore,
    private val streamCrypto: StreamCrypto,
    private val wrappedKeyRepository: WrappedKeyRepository,
    private val settingsRepository: SettingsRepository,
    private val fileImporter: FileImporter,
    private val mediaMetadataExtractor: MediaMetadataExtractor
) : FileRepository {

    override suspend fun resolveImportFolder(relativePath: String, parentId: String?): String? =
        if (relativePath.isBlank()) {
            parentId
        } else {
            folderPathResolver.resolveOrCreate(relativePath, startParentId = parentId)
        }

    override suspend fun sweepImportOrphans() {
        fileDao.reclaimableLocalCopies()
            .filter { fileImporter.isStaged(it.localPath) }
            .forEach { ref ->
                File(ref.localPath).delete()
                fileDao.setLocalPath(ref.id, null)
            }
        fileImporter.sweepOrphans(fileDao.allLocalPaths().toSet())
    }

    override fun pagedFiles(spec: FileQuerySpec): Flow<PagingData<DriveFile>> =
        activeChannel.observe().flatMapLatest { chatId ->
            Pager(
                config = PagingConfig(
                    pageSize = 60,
                    prefetchDistance = 120,
                    enablePlaceholders = true,
                    jumpThreshold = 240
                ),
                pagingSourceFactory = {
                    OffsetRefreshPagingSource(
                        fileDao.pagingSource(FileQueryBuilder.build(spec.copy(chatId = chatId)))
                    )
                }
            ).flow.map { paging -> paging.map { it.toDomain() } }
        }

    override fun pagedGallery(spec: FileQuerySpec): Flow<PagingData<GalleryEntry>> =
        activeChannel.observe().flatMapLatest { chatId ->
            Pager(
                config = PagingConfig(
                    pageSize = 90,
                    prefetchDistance = 180,
                    enablePlaceholders = true,
                    jumpThreshold = 360
                ),
                pagingSourceFactory = {
                    OffsetRefreshPagingSource(
                        fileDao.galleryPagingSource(
                            FileQueryBuilder.buildGallery(spec.copy(chatId = chatId))
                        )
                    )
                }
            ).flow.map { paging ->
                paging.map { row ->
                    row.file?.let { GalleryEntry.Item(it.toDomain()) }
                        ?: GalleryEntry.Day(dayStartOf(row.day))
                }
            }
        }

    override fun galleryDays(spec: FileQuerySpec): Flow<List<GalleryDay>> =
        activeChannel.observe().flatMapLatest { chatId ->
            fileDao.observeGalleryDays(FileQueryBuilder.buildGalleryDays(spec.copy(chatId = chatId)))
                .map { rows -> rows.map { GalleryDay(dayStartOf(it.day), it.count) } }
        }

    private fun dayStartOf(day: String): Long =
        LocalDate.parse(day).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    override fun observeFiles(spec: FileQuerySpec): Flow<List<DriveFile>> =
        activeChannel.observe().flatMapLatest { chatId ->
            fileDao.observeList(FileQueryBuilder.build(spec.copy(chatId = chatId)))
                .map { list -> list.map { it.toDomain() } }
        }

    override suspend fun fileIdsInTree(folderId: String): List<String> {
        val ids = mutableListOf<String>()
        var frontier = listOf(folderId)
        var guard = 0
        val chatId = activeChannel.id()
        while (frontier.isNotEmpty() && guard++ < MAX_FOLDER_DEPTH) {
            for (id in frontier) {
                ids += fileDao.filesInFolder(id, chatId).map { it.id }
            }
            frontier = frontier.flatMap { parent ->
                folderDao.childrenOf(parent, chatId).map { it.id }
            }
        }
        return ids
    }

    override suspend fun fileIds(spec: FileQuerySpec): List<String> =
        fileDao.idList(FileQueryBuilder.buildIds(spec.copy(chatId = activeChannel.id())))

    override fun observeFile(id: String): Flow<DriveFile?> =
        fileDao.observeById(id).map { it?.toDomain() }

    override suspend fun getFile(id: String): DriveFile? = fileDao.byId(id)?.toDomain()

    override suspend fun getFiles(ids: List<String>): List<DriveFile> =
        rowsByIds(ids).map { it.toDomain() }

    override fun observeRecent(limit: Int): Flow<List<DriveFile>> =
        activeChannel.observe().flatMapLatest { chatId ->
            fileDao.observeRecent(limit, chatId).map { list -> list.map { it.toDomain() } }
        }

    override fun observeAlbums(
        showHidden: Boolean,
        showArchived: Boolean
    ): Flow<List<MediaAlbum>> =
        activeChannel.observe().flatMapLatest { chatId ->
            fileDao.observeAlbumsScoped(showHidden, showArchived, chatId).map { list ->
                list.map { it.toDomain() }
            }
        }

    override fun observeFolders(
        parentId: String?,
        showHidden: Boolean,
        showArchived: Boolean,
        sortField: FileSortField,
        sortDirection: SortDirection
    ): Flow<List<DriveFolder>> =
        activeChannel.observe().flatMapLatest { chatId ->
            folderDao.observeChildrenWithCountsScoped(parentId, chatId, showHidden, showArchived)
                .withBackupCounts(chatId)
                .map { it.sortedBy(sortField, sortDirection) }
                .distinctUntilChanged()
        }

    /**
     * Attaches subtree backup totals to every folder in the list, so the folder marker shows
     * red with the number of files its "upload folder alone" tap would queue, or green once
     * every file underneath (subfolders included) has a copy in the channel.
     */
    private fun Flow<List<FolderWithCount>>.withBackupCounts(
        chatId: Long?
    ): Flow<List<DriveFolder>> =
        combine(
            this,
            fileDao.observeBackupCountsByFolder(chatId),
            folderDao.observeAllFolders(chatId)
        ) { folders, counts, all ->
            val subtree = backupSubtreeCounts(folders.map { it.folder.id }, counts, all)
            folders.map { row ->
                val totals = subtree[row.folder.id]
                row.toDomain().copy(
                    notBackedUpCount = totals?.pending ?: 0,
                    subtreeFileCount = totals?.total ?: row.fileCount
                )
            }
        }

    private data class SubtreeTotals(val total: Int, val pending: Int)

    /**
     * Sums direct totals over every descendant folder. Children are indexed once so the walk is
     * linear in the number of folders instead of quadratic.
     */
    private fun backupSubtreeCounts(
        visibleIds: List<String>,
        counts: List<FolderBackupCount>,
        all: List<FolderEntity>
    ): Map<String, SubtreeTotals> {
        val direct = counts.associateBy { it.folderId }
        val childrenOf = HashMap<String, MutableList<String>>()
        for (folder in all) {
            val parent = folder.parentId ?: continue
            childrenOf.getOrPut(parent) { mutableListOf() }.add(folder.id)
        }
        val memo = HashMap<String, SubtreeTotals>()
        fun subtreeOf(folderId: String, depth: Int, visiting: MutableSet<String>): SubtreeTotals {
            memo[folderId]?.let { return it }
            if (depth > FOLDER_DEPTH_GUARD || !visiting.add(folderId)) return SubtreeTotals(0, 0)
            val own = direct[folderId]
            var total = own?.total ?: 0
            var pending = own?.pending ?: 0
            childrenOf[folderId]?.forEach { childId ->
                val child = subtreeOf(childId, depth + 1, visiting)
                total += child.total
                pending += child.pending
            }
            visiting.remove(folderId)
            return SubtreeTotals(total, pending).also { memo[folderId] = it }
        }
        return visibleIds.associateWith { subtreeOf(it, 0, HashSet()) }
    }


    /**
     * Folders carry no size, type or backup state, so those fields fall back to
     * the name while still honouring the chosen direction.
     */
    private fun List<DriveFolder>.sortedBy(
        field: FileSortField,
        direction: SortDirection
    ): List<DriveFolder> {
        val ordered = when (field) {
            FileSortField.DATE_MODIFIED -> sortedBy { it.modifiedAt }
            FileSortField.DATE_ADDED -> sortedBy { it.createdAt }
            FileSortField.SIZE -> sortedBy { it.fileCount + it.folderCount }
            else -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        }
        return if (direction == SortDirection.ASCENDING) ordered else ordered.reversed()
    }

    override fun searchFolders(
        nameQuery: String,
        showHidden: Boolean,
        showArchived: Boolean
    ): Flow<List<DriveFolder>> =
        activeChannel.observe().flatMapLatest { chatId ->
            folderDao.observeMatchingWithCountsScoped(
                pattern = "%${escapeLike(nameQuery)}%",
                chatId = chatId,
                showHidden = showHidden,
                showArchived = showArchived,
                limit = FOLDER_SEARCH_LIMIT
            ).withBackupCounts(chatId).distinctUntilChanged()
        }

    override fun observeStorageByCategory(): Flow<List<StorageSlice>> =
        activeChannel.observe().flatMapLatest { chatId ->
            fileDao.observeUsageByCategory(chatId).map { rows ->
                rows.map { StorageSlice(it.category, it.fileCount, it.totalBytes) }
            }
        }

    override fun observeFolder(id: String): Flow<DriveFolder?> =
        folderDao.observeById(id).map { it?.toDomain() }

    override suspend fun getFolder(id: String): DriveFolder? = folderDao.byId(id)?.toDomain()

    override fun observeFavoriteFolders(): Flow<List<DriveFolder>> =
        activeChannel.observe().flatMapLatest { chatId ->
            folderDao.observeFavorites(chatId).withBackupCounts(chatId).distinctUntilChanged()
        }

    override fun observeAvailableOfflineFolders(): Flow<List<DriveFolder>> =
        activeChannel.observe().flatMapLatest { chatId ->
            folderDao.observeAvailableOffline(chatId).withBackupCounts(chatId)
                .distinctUntilChanged()
        }

    override fun observeAvailableOfflineMissingIds(): Flow<List<String>> =
        activeChannel.observe().flatMapLatest { chatId ->
            fileDao.observeAvailableOfflineMissingIds(chatId)
        }

    override fun observeArchivedFolders(): Flow<List<DriveFolder>> =
        activeChannel.observe().flatMapLatest { chatId ->
            folderDao.observeArchived(chatId).withBackupCounts(chatId).distinctUntilChanged()
        }

    override fun observeHiddenFolders(): Flow<List<DriveFolder>> =
        activeChannel.observe().flatMapLatest { chatId ->
            folderDao.observeHidden(chatId).withBackupCounts(chatId).distinctUntilChanged()
        }

    override suspend fun folderNamesIn(parentId: String?): List<String> =
        folderDao.namesIn(parentId, activeChannel.id())

    override suspend fun fileIdsNamed(folderId: String?, name: String): List<String> =
        fileDao.idsNamedInFolder(folderId, name, activeChannel.id())

    override suspend fun createFolder(parentId: String?, name: String): AppResult<DriveFolder> {
        val sanitized = FileNameUtils.sanitize(name)
        val siblings = folderDao.namesIn(parentId, activeChannel.id())
        if (siblings.any { it.equals(sanitized, ignoreCase = true) }) {
            return AppResult.Failure(AppError.FolderNameTaken)
        }
        val now = System.currentTimeMillis()
        val folder = FolderEntity(
            id = UUID.randomUUID().toString(),
            chatId = activeChannel.id(),
            parentId = parentId,
            name = sanitized,
            createdAt = now,
            modifiedAt = now,
            changedAt = now
        )
        folderDao.upsert(folder)
        markFolderStateDirty()
        return AppResult.Success(folder.toDomain())
    }

    override suspend fun renameFile(id: String, newName: String): AppResult<Unit> {
        val file = fileDao.byId(id) ?: return AppResult.Failure(AppError.NotFound)
        val sanitized = FileNameUtils.sanitize(newName)
        val siblingNames = fileDao.namesInFolderExcluding(file.folderId, id)
        val unique = FileNameUtils.uniqueName(sanitized) { candidate ->
            siblingNames.any { it.equals(candidate, ignoreCase = true) }
        }
        if (unique == file.name) return AppResult.Success(Unit)
        val now = System.currentTimeMillis()
        fileDao.rename(id, unique, now)

        file.localPath?.let { path ->
            val localFile = File(path)
            if (localFile.exists()) {
                val renamed = File(localFile.parentFile, unique)
                if (localFile.renameTo(renamed)) {
                    fileDao.setLocalPath(id, renamed.absolutePath)
                }
            }
        }
        markFilesDirty(listOf(id))
        return AppResult.Success(Unit)
    }

    override suspend fun renameFolder(id: String, newName: String): AppResult<Unit> {
        val folder = folderDao.byId(id) ?: return AppResult.Failure(AppError.NotFound)
        val sanitized = FileNameUtils.sanitize(newName)
        if (sanitized == folder.name) return AppResult.Success(Unit)
        val siblings = folderDao.namesInExcluding(
            folder.parentId,
            activeChannel.id(),
            id
        )
        if (siblings.any { it.equals(sanitized, ignoreCase = true) }) {
            return AppResult.Failure(AppError.FolderNameTaken)
        }
        folderDao.rename(id, sanitized, System.currentTimeMillis())
        markFolderStateDirty()
        markFolderContentsDirty(id)
        return AppResult.Success(Unit)
    }

    override suspend fun moveFiles(ids: List<String>, targetFolderId: String?): AppResult<Unit> {
        if (targetFolderId != null && folderDao.byId(targetFolderId) == null) {
            return AppResult.Failure(AppError.NotFound)
        }
        val now = System.currentTimeMillis()
        ids.chunked(SQL_BATCH).forEach { fileDao.move(it, targetFolderId, now) }
        markFilesDirty(ids)
        return AppResult.Success(Unit)
    }

    override suspend fun copyFiles(
        ids: List<String>,
        targetFolderId: String?
    ): AppResult<Int> {
        if (targetFolderId != null && folderDao.byId(targetFolderId) == null) {
            return AppResult.Failure(AppError.NotFound)
        }
        val existingNames = fileDao.namesInFolder(targetFolderId).toMutableList()
        var copied = 0
        var lastError: AppError? = null

        for (source in rowsByIds(ids)) {
            val name = FileNameUtils.uniqueName(source.name) { candidate ->
                existingNames.any { it.equals(candidate, ignoreCase = true) }
            }
            val now = System.currentTimeMillis()
            val copy = source.copy(
                id = UUID.randomUUID().toString(),
                folderId = targetFolderId,
                name = name,
                chatId = null,
                messageId = null,
                remoteFileId = null,
                remoteUniqueId = null,
                backupState = BackupState.NONE,
                localPath = duplicateLocalCopy(source.localPath, name),
                trashedAt = null,
                preTrashFolderId = null,
                addedAt = now,
                modifiedAt = now
            )

            val remoteFileId = source.remoteFileId
            val sourceChatId = source.chatId
            if (remoteFileId != null && sourceChatId != null) {
                when (val result = copyRemote(copy, remoteFileId, sourceChatId)) {
                    is AppResult.Success -> {
                        fileDao.upsert(result.value)
                        existingNames.add(name)
                        copied++
                    }

                    is AppResult.Failure -> lastError = result.error
                }
            } else {
                fileDao.upsert(copy)
                existingNames.add(name)
                copied++
            }
        }
        return if (copied == 0 && lastError != null) {
            AppResult.Failure(lastError)
        } else {
            AppResult.Success(copied)
        }
    }

    private suspend fun copyRemote(
        copy: FileEntity,
        remoteFileId: String,
        chatId: Long
    ): AppResult<FileEntity> = try {
        val manifest = RemoteFileManifest(
            fileId = copy.id,
            name = copy.name,
            folderPath = folderPathResolver.pathOf(copy.folderId),
            folderId = copy.folderId,
            mimeType = copy.mimeType,
            sizeBytes = copy.sizeBytes,
            contentHash = copy.contentHash,
            hidden = copy.isHidden,
            archived = copy.isArchived,
            favorite = copy.isFavorite,
            encrypted = copy.isEncrypted,
            createdAt = copy.createdAt,
            modifiedAt = copy.modifiedAt,
            width = copy.width,
            height = copy.height,
            durationMs = copy.durationMs
        )
        val document = telegramClient.copyDocument(
            chatId = chatId,
            remoteFileId = remoteFileId,
            fileName = if (copy.isEncrypted) "${copy.id}.tde" else copy.name,
            mimeType = if (copy.isEncrypted) "application/octet-stream" else copy.mimeType,
            caption = manifestCodec.encode(manifest, copy.isEncrypted)
        )
        AppResult.Success(
            copy.copy(
                chatId = document.chatId,
                messageId = document.messageId,
                remoteFileId = document.remoteFileId,
                remoteUniqueId = document.uniqueFileId,
                backupState = BackupState.BACKED_UP
            )
        )
    } catch (e: TelegramException) {
        AppResult.Failure(
            if (e.isRateLimit) AppError.RateLimited(e.retryAfterSeconds ?: 0)
            else AppError.TelegramError(e.code, e.message)
        )
    }

    private fun duplicateLocalCopy(sourcePath: String?, name: String): String? {
        val source = sourcePath?.let(::File)?.takeIf { it.exists() } ?: return null
        val target = File(source.parentFile, name)
        return runCatching { source.copyTo(target, overwrite = false).absolutePath }
            .getOrNull()
    }

    override suspend fun moveFolder(id: String, targetParentId: String?): AppResult<Unit> {
        if (FolderCycleCheck.createsCycle(id, targetParentId, ancestorsOf(targetParentId))) {
            return AppResult.Failure(
                AppError.FolderInsideItself
            )
        }
        folderDao.move(id, targetParentId, System.currentTimeMillis())
        markFolderStateDirty()
        markFolderContentsDirty(id)
        return AppResult.Success(Unit)
    }

    override fun observeReclaimableBytes(): Flow<Long> =
        activeChannel.observe().flatMapLatest { chatId ->
            fileDao.observeReclaimableBytes(chatId)
        }

    override suspend fun freeUpSpace(): AppResult<LocalCleanup> =
        deleteLocalCopy(fileDao.reclaimableFileIds(activeChannel.id()))

    override fun needsLocalCopyConsent(): Boolean = localCopyDeleter.needsUserConsent()

    private suspend fun ancestorsOf(folderId: String?): List<String> {
        val chain = mutableListOf<String>()
        var cursor = folderId
        var guard = 0
        while (cursor != null && guard++ < MAX_FOLDER_DEPTH) {
            chain += cursor
            cursor = folderDao.byId(cursor)?.parentId
        }
        return chain
    }

    /**
     * Marks rows by folder instead of walking files: a rename can cover thousands of captions
     * without blocking the caller.
     */
    private suspend fun markFolderContentsDirty(folderId: String) {
        var frontier = listOf(folderId)
        var guard = 0
        while (frontier.isNotEmpty() && guard++ < MAX_FOLDER_DEPTH) {
            frontier.chunked(SQL_BATCH).forEach { fileDao.markPendingPublishInFolders(it) }
            frontier = frontier.flatMap { parent ->
                folderDao.childrenOf(parent, activeChannel.id()).map { it.id }
            }
        }
        publishScheduler.kick()
    }

    private suspend fun markFilesDirty(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(SQL_BATCH).forEach { fileDao.markPendingPublish(it) }
        publishScheduler.kick()
    }

    private suspend fun markFolderStateDirty() {
        folderDao.markPendingPublish()
        publishScheduler.kick()
    }

    override suspend fun setFilesAvailableOffline(ids: List<String>, available: Boolean) {
        ids.chunked(SQL_BATCH).forEach { fileDao.setAvailableOffline(it, available) }
    }

    override suspend fun setFolderAvailableOffline(id: String, available: Boolean) {
        folderDao.setAvailableOffline(id, available)
    }

    override suspend fun setFilesFavorite(ids: List<String>, favorite: Boolean) {
        ids.chunked(SQL_BATCH).forEach { fileDao.setFavorite(it, favorite) }
        markFilesDirty(ids)
    }

    override suspend fun setFilesHidden(ids: List<String>, hidden: Boolean) {
        ids.chunked(SQL_BATCH).forEach { fileDao.setHidden(it, hidden) }
        markFilesDirty(ids)
    }

    override suspend fun setFilesArchived(ids: List<String>, archived: Boolean) {
        ids.chunked(SQL_BATCH).forEach { fileDao.setArchived(it, archived) }
        markFilesDirty(ids)
    }

    override suspend fun setFolderFavorite(id: String, favorite: Boolean) {
        folderDao.setFavorite(id, favorite, System.currentTimeMillis())
        markFolderStateDirty()
    }

    override suspend fun setFolderHidden(id: String, hidden: Boolean) {
        folderDao.setHidden(id, hidden, System.currentTimeMillis())
        markFolderStateDirty()
    }

    override suspend fun setFolderArchived(id: String, archived: Boolean) {
        folderDao.setArchived(id, archived, System.currentTimeMillis())
        markFolderStateDirty()
    }

    override suspend fun importLocalFile(
        localPath: String,
        folderId: String?,
        displayName: String?
    ): AppResult<DriveFile> {
        val source = File(localPath)
        if (!source.exists() || !source.isFile) return AppResult.Failure(AppError.NotFound)
        fileDao.byLocalPath(localPath, activeChannel.id())?.takeIf { it.trashedAt == null }?.let {
            if (it.messageId == null || holdsSameContent(it, source)) {
                return AppResult.Success(it.toDomain())
            }
            fileDao.setLocalPath(it.id, null)
        }
        reviveTrashedCopy(localPath) { folderId }?.let { return AppResult.Success(it) }

        val name = fileDao.freeNameIn(folderId, displayName ?: source.name)
        val mime = MimeTypes.fromFileName(name)
        val now = System.currentTimeMillis()
        val capturedAt = mediaMetadataExtractor.extract(source, mime).capturedAt
        val entity = FileEntity(
            id = UUID.randomUUID().toString(),
            chatId = activeChannel.id(),
            folderId = folderId,
            name = name,
            sizeBytes = source.length(),
            mimeType = mime,
            category = FileCategory.fromMimeType(mime),
            localPath = source.absolutePath,
            contentHash = null,
            messageId = null,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = BackupState.NONE,
            createdAt = capturedAt ?: source.lastModified().takeIf { it > 0 } ?: now,
            modifiedAt = source.lastModified().takeIf { it > 0 } ?: now,
            addedAt = now
        )
        fileDao.upsert(entity)
        return AppResult.Success(entity.toDomain())
    }

    override fun observeFilesByIds(ids: List<String>): Flow<List<DriveFile>> {
        if (ids.isEmpty()) return flowOf(emptyList())
        return combine(ids.chunked(SQL_BATCH).map { fileDao.observeByIds(it) }) { batches ->
            batches.flatMap { rows -> rows.map { it.toDomain() } }
        }
    }

    override suspend fun filesByIds(ids: List<String>): List<DriveFile> =
        rowsByIds(ids).map { it.toDomain() }

    private suspend fun rowsByIds(ids: List<String>): List<FileEntity> =
        ids.chunked(SQL_BATCH).flatMap { fileDao.byIds(it) }

    override suspend fun reconcileLocalCopies(ids: List<String>) {
        rowsByIds(ids)
            .filter { entity -> entity.localPath?.let { !File(it).exists() } == true }
            .forEach { entity -> fileDao.setLocalPath(entity.id, null) }
    }

    override suspend fun saveNote(
        fileId: String?,
        folderId: String?,
        title: String,
        body: String
    ): AppResult<String> {
        val name = noteStore.fileName(title.ifBlank { fallbackTitle(body) })
        val existing = fileId?.let { fileDao.byId(it) }
        val file = noteStore.write(name, body, existing?.localPath)
        val now = System.currentTimeMillis()

        if (existing == null) {
            return when (val imported = importLocalFile(file.absolutePath, folderId, name)) {
                is AppResult.Success -> AppResult.Success(imported.value.id)
                is AppResult.Failure -> AppResult.Failure(imported.error)
            }
        }

        val partMessages = filePartDao.partsOf(existing.id)
            .mapNotNull { part ->
                val pChat = part.chatId
                val pMsg = part.messageId
                if (pChat != null && pMsg != null) pChat to pMsg else null
            }
        val chatId = existing.chatId
        val messageId = existing.messageId
        val remoteByChat = (
            listOfNotNull(if (chatId != null && messageId != null) chatId to messageId else null) +
                partMessages
            )
            .distinct()
            .groupBy({ it.first }, { it.second })
        for ((targetChatId, messageIds) in remoteByChat) {
            runCatching { telegramClient.deleteMessages(targetChatId, messageIds) }
        }
        filePartDao.deleteFor(listOf(existing.id))
        fileDao.upsert(
            existing.copy(
                name = name,
                localPath = file.absolutePath,
                sizeBytes = file.length(),
                partCount = 1,
                contentHash = null,
                messageId = null,
                remoteFileId = null,
                remoteUniqueId = null,
                backupState = BackupState.NONE,
                modifiedAt = now
            )
        )
        return AppResult.Success(existing.id)
    }

    override suspend fun linkPreview(url: String): LinkMetadata? {
        val prefs = settingsRepository.preferences.first()
        if (!prefs.linkPreviews || (prefs.encryptFiles && prefs.keyBackupCreated)) return null
        return telegramClient.linkPreview(url, withImage = true)
    }

    override suspend fun readNote(fileId: String): AppResult<String> {
        val entity = fileDao.byId(fileId) ?: return AppResult.Failure(AppError.NotFound)
        entity.localPath?.let(noteStore::read)?.let { return AppResult.Success(it) }
        val fetched = fetchNoteBody(entity) ?: return AppResult.Failure(AppError.NoRemoteCopy)
        return AppResult.Success(fetched)
    }

    private suspend fun fetchNoteBody(entity: FileEntity): String? {
        val remoteFileId = entity.remoteFileId ?: return null
        var downloaded: String? = null
        telegramClient.downloadDocument(remoteFileId).collect { event ->
            if (event is TelegramDownloadEvent.Completed) downloaded = event.localPath
        }
        val source = downloaded?.let(::File)?.takeIf { it.exists() }
        if (source == null) {
            runCatching { telegramClient.deleteLocalCopy(remoteFileId) }
            return null
        }

        val body = runCatching {
            if (entity.isEncrypted) {
                val key = wrappedKeyRepository.get(CryptoKeys.CONTENT) ?: return@runCatching null
                val buffer = ByteArrayOutputStream()
                source.inputStream().buffered().use { input ->
                    streamCrypto.decryptStream(key, input, buffer)
                }
                buffer.toByteArray().toString(Charsets.UTF_8)
            } else {
                source.readText()
            }
        }.getOrNull()
        runCatching { telegramClient.deleteLocalCopy(remoteFileId) }
        return body
    }

    private fun fallbackTitle(body: String): String {
        val trimmed = body.trim()
        val firstLine = trimmed.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().trim()
        val single = trimmed.lineSequence().count { it.isNotBlank() } == 1
        if (single && firstLine.startsWith("http", ignoreCase = true)) {
            runCatching { URI(firstLine).host }.getOrNull()
                ?.removePrefix("www.")
                ?.takeIf { it.isNotEmpty() }
                ?.let { return it }
        }
        return Markdown.plain(firstLine).take(NOTE_TITLE_LIMIT)
    }

    override suspend fun findDuplicate(localPath: String): DriveFile? {
        val source = File(localPath)
        if (!source.exists() || !source.isFile) return null

        // Rows without a remote copy do not count, so an interrupted upload can be retried.
        fileDao.byLocalPath(source.absolutePath, activeChannel.id())
            ?.takeIf { it.trashedAt == null && it.messageId != null && holdsSameContent(it, source) }
            ?.let { return it.toDomain() }

        val candidates = fileDao.liveMatchesBySize(source.length(), activeChannel.id())
        if (candidates.isEmpty()) return null

        val localHash = Hashing.sha256(source) ?: return null
        return candidates.firstOrNull { it.contentHash == localHash }?.toDomain()
    }

    private fun holdsSameContent(entity: FileEntity, source: File): Boolean {
        if (entity.sizeBytes != source.length()) return false
        val hash = entity.contentHash ?: return true
        return Hashing.sha256(source) == hash
    }

    override suspend fun reviveTrashedCopy(
        localPath: String,
        folderId: suspend () -> String?
    ): DriveFile? {
        val source = File(localPath)
        if (!source.exists() || !source.isFile) return null

        val candidates = fileDao.trashedMatches(
            source.name,
            source.length(),
            activeChannel.id()
        )
        if (candidates.isEmpty()) return null

        val localHash = Hashing.sha256(source) ?: return null
        val match = candidates.firstOrNull { it.contentHash == localHash } ?: return null

        val now = System.currentTimeMillis()
        fileDao.restoreFromTrash(listOf(match.id))
        fileDao.move(listOf(match.id), folderId(), now)
        fileDao.setLocalPath(match.id, source.absolutePath)
        markFilesDirty(listOf(match.id))
        return fileDao.byId(match.id)?.toDomain()
    }

    override suspend fun deleteLocalCopy(ids: List<String>): AppResult<LocalCleanup> {
        val kept = ids.chunked(SQL_BATCH).flatMapTo(mutableSetOf()) { fileDao.keptOfflineIds(it) }
        val candidates = rowsByIds(ids - kept).filter { entity ->
            entity.localPath != null &&
                    entity.messageId != null &&
                    entity.backupState == BackupState.BACKED_UP
        }
        if (candidates.isEmpty()) {
            return AppResult.Success(LocalCleanup(0, keptOffline = kept.size))
        }

        val cleanup = localCopyDeleter.delete(candidates.mapNotNull { it.localPath })
        if (cleanup.consentRequest != null) return AppResult.Success(cleanup)

        val gone = candidates.filter { entity ->
            entity.localPath?.let(localCopyDeleter::isGone) == true
        }
        gone.chunked(SQL_BATCH).forEach { batch -> fileDao.clearLocalPaths(batch.map { it.id }) }
        return AppResult.Success(LocalCleanup(gone.size, keptOffline = kept.size))
    }

    override suspend fun duplicateGroups(limit: Int): List<DuplicateGroup> {
        val chatId = activeChannel.observe().first()
        val hashGroups = fileDao.duplicateHashGroups(chatId, limit).mapNotNull { row ->
            val files = fileDao.byContentHash(row.groupKey, chatId).map { it.toDomain() }
            if (files.size < 2) return@mapNotNull null
            DuplicateGroup(
                key = "hash:${row.groupKey}",
                name = files.first().name,
                sizeBytes = row.sizeBytes,
                files = files,
                wastedBytes = row.totalBytes - row.sizeBytes
            )
        }
        val nameSizeGroups = fileDao.duplicateNameSizeGroups(chatId, limit).mapNotNull { row ->
            val files = fileDao.byNameAndSize(row.groupKey, row.sizeBytes, chatId).map { it.toDomain() }
            if (files.size < 2) return@mapNotNull null
            DuplicateGroup(
                key = "name:${row.groupKey}:${row.sizeBytes}",
                name = row.groupKey,
                sizeBytes = row.sizeBytes,
                files = files,
                wastedBytes = row.totalBytes - row.sizeBytes
            )
        }
        return (hashGroups + nameSizeGroups)
            .sortedByDescending { it.wastedBytes }
            .take(limit)
    }

    companion object {
        private const val MAX_FOLDER_DEPTH = 64
        private const val SQL_BATCH = 500
        private const val FOLDER_SEARCH_LIMIT = 200

        private const val FOLDER_DEPTH_GUARD = 32
        private const val NOTE_TITLE_LIMIT = 60
    }

    private fun escapeLike(value: String): String =
        value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
