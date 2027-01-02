package com.drdisagree.teledrive.presentation.preview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.DeleteConsentRequest
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.core.media.MediaSourceFactory
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.LinkMetadata
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.PlaybackPositionRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.UserNotices
import com.drdisagree.teledrive.presentation.common.folderPathOf
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.presentation.components.FileInfoTarget
import com.drdisagree.teledrive.presentation.downloads.DownloadPrompt
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_kept_offline_copies
import com.drdisagree.teledrive.resources.files_share_needs_local
import com.drdisagree.teledrive.resources.message_download_queued
import com.drdisagree.teledrive.resources.message_file_deleted
import com.drdisagree.teledrive.resources.message_moved_to_trash
import com.drdisagree.teledrive.resources.message_renamed
import com.drdisagree.teledrive.resources.message_upload_queued
import com.drdisagree.teledrive.resources.preview_added_favorites
import com.drdisagree.teledrive.resources.preview_archived
import com.drdisagree.teledrive.resources.preview_hidden
import com.drdisagree.teledrive.resources.preview_local_copy_removed
import com.drdisagree.teledrive.resources.preview_nothing_to_remove
import com.drdisagree.teledrive.resources.preview_removed_favorites
import com.drdisagree.teledrive.resources.preview_unarchived
import com.drdisagree.teledrive.resources.preview_unhidden
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class PreviewViewModel(
    savedStateHandle: SavedStateHandle,
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val transferRepository: TransferRepository,
    private val settingsRepository: SettingsRepository,
    private val contentResolver: PreviewContentResolver,
    private val mediaSourceFactory: MediaSourceFactory,
    private val localStreamServer: LocalStreamServer,
    private val notices: UserNotices,
    private val playbackPositions: PlaybackPositionRepository,
    private val fileActions: PreviewFileActions
) : ViewModel() {

    private val route: Route.Preview = savedStateHandle.toRoute()

    private val _uiState = MutableStateFlow(PreviewUiState())
    val uiState: StateFlow<PreviewUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _infoTarget = MutableStateFlow<FileInfoTarget?>(null)
    val infoTarget: StateFlow<FileInfoTarget?> = _infoTarget.asStateFlow()

    private val contentCache = mutableMapOf<String, StateFlow<PreviewContent>>()

    private val removedHere = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            val target = fileRepository.getFile(route.fileId)
            if (target == null) {
                _uiState.update { it.copy(closed = true) }
                return@launch
            }

            val prefs = settingsRepository.preferences.first()
            val categories = route.categories
                ?.split(CATEGORY_SEPARATOR)
                ?.mapNotNull { name -> runCatching { FileCategory.valueOf(name) }.getOrNull() }
                .orEmpty()
            val sortField = route.sortField
                ?.let { name -> runCatching { FileSortField.valueOf(name) }.getOrNull() }
                ?: prefs.sortField

            val spec = FileQuerySpec(
                folderId = route.folderId,
                filterByFolder = route.filterByFolder,
                categories = categories,
                nameQuery = route.nameQuery,
                favoritesOnly = route.favoritesOnly,
                availableOfflineOnly = route.availableOfflineOnly,
                hiddenOnly = route.hiddenOnly,
                archivedOnly = route.archivedOnly,
                showHidden = route.hiddenOnly || route.showHidden || target.isHidden,
                showArchived = route.archivedOnly || route.showArchived || target.isArchived,
                sortField = sortField,
                sortDirection = if (route.sortDescending) {
                    SortDirection.DESCENDING
                } else {
                    SortDirection.ASCENDING
                }
            )

            val ids = fileRepository.fileIds(spec)
            allowedMediaIds = ids.toHashSet()
            val mediaCategories = if (categories.isEmpty()) {
                MEDIA_CATEGORIES
            } else {
                categories.filter { it in MEDIA_CATEGORIES }
            }
            mediaSpec = if (mediaCategories.isEmpty()) null else spec.copy(categories = mediaCategories)

            val position = ids.indexOf(target.id)
            val files = if (position < 0) {
                listOf(target)
            } else {
                val opened = PageWindow(ids, position, PAGE_WINDOW)
                window = opened
                filesFor(opened.initial)
            }

            _uiState.update {
                it.copy(
                    files = files,
                    initialIndex = files.indexOfFirst { file -> file.id == target.id }
                        .coerceAtLeast(0),
                    ready = true
                )
            }
        }
    }

    private var window: PageWindow? = null
    private var extending = false
    private var pageJob: Job? = null
    private var prepareGeneration = 0
    private var mediaSpec: FileQuerySpec? = null
    private var allowedMediaIds: Set<String> = emptySet()
    private var mediaQueueRequested = false

    private val _mediaQueue = MutableStateFlow(PreviewMediaQueue())
    val mediaQueue: StateFlow<PreviewMediaQueue> = _mediaQueue.asStateFlow()

    private suspend fun filesFor(ids: List<String>): List<DriveFile> {
        val byId = fileRepository.getFiles(ids).associateBy { it.id }
        return ids.mapNotNull { id -> byId[id]?.takeIf { it.id !in removedHere } }
    }

    fun onPageShown(fileId: String) {
        val files = _uiState.value.files
        val index = files.indexOfFirst { it.id == fileId }
        if (index < 0) return

        val shownCategory = files[index].category
        if (shownCategory == FileCategory.VIDEO || shownCategory == FileCategory.AUDIO) {
            ensureMediaQueue()
        }

        val nearby = files.subList(
            (index - CONTENT_KEPT).coerceAtLeast(0),
            (index + CONTENT_KEPT + 1).coerceAtMost(files.size)
        ).mapTo(HashSet()) { it.id }
        contentCache.keys.retainAll(nearby)

        val activeWindow = window
        if (activeWindow != null && !extending) extendWindow(activeWindow, fileId)
    }

    private fun extendWindow(activeWindow: PageWindow, fileId: String) {
        if (activeWindow.keepAround(fileId, PAGE_WINDOW * 2)) {
            _uiState.update { state -> state.copy(files = state.files.filter { activeWindow.covers(it.id) }) }
        }

        val kept = _uiState.value.files
        val position = kept.indexOfFirst { it.id == fileId }
        val forward = position >= kept.size - PAGE_MARGIN && activeWindow.hasAfter
        val backward = position < PAGE_MARGIN && activeWindow.hasBefore
        if (!forward && !backward) return

        extending = true
        pageJob = viewModelScope.launch {
            try {
                if (forward) appendWindowPage(activeWindow, after = true)
                if (backward) appendWindowPage(activeWindow, after = false)
            } finally {
                if (this@PreviewViewModel.window === activeWindow) extending = false
            }
        }
    }

    private suspend fun appendWindowPage(activeWindow: PageWindow, after: Boolean) {
        if (window !== activeWindow) return
        val more = filesFor(if (after) activeWindow.after() else activeWindow.before())
        if (window !== activeWindow) return
        _uiState.update { state ->
            val merged = if (after) state.files + more else more + state.files
            state.copy(files = merged.distinctBy { it.id })
        }
    }

    private fun ensureMediaQueue() {
        val spec = mediaSpec
        if (spec != null && !mediaQueueRequested) {
            mediaQueueRequested = true
            viewModelScope.launch {
                val matching = fileRepository.fileIds(spec)
                val filtered = matching.filter { it in allowedMediaIds && it !in removedHere }
                _mediaQueue.value = PreviewMediaQueue(filtered)
            }
        }
    }

    suspend fun preparePage(fileId: String): Int? {
        val existing = _uiState.value.files.indexOfFirst { it.id == fileId }
        val recentered = window?.recenteredAt(fileId)
        var result: Int? = null

        if (existing >= 0) {
            prepareGeneration++
            result = existing
        } else if (recentered != null) {
            val token = ++prepareGeneration
            val loaded = filesFor(recentered.initial)
            val targetIndex = loaded.indexOfFirst { it.id == fileId }
            if (token == prepareGeneration && targetIndex >= 0) {
                pageJob?.cancel()
                pageJob = null
                extending = false
                window = recentered
                _uiState.update { state ->
                    state.copy(
                        files = loaded,
                        initialIndex = targetIndex,
                        windowGeneration = state.windowGeneration + 1
                    )
                }
                result = targetIndex
            }
        }

        return result
    }

    val backgroundPlayback: StateFlow<Boolean> = settingsRepository.preferences
        .map { it.backgroundPlayback }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val autoplayMedia: StateFlow<Boolean> = settingsRepository.preferences
        .map { it.autoplayMedia }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val preferredAudioLanguage: StateFlow<String> = settingsRepository.preferences
        .map { it.preferredAudioLanguage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val preferredSubtitleLanguage: StateFlow<String> = settingsRepository.preferences
        .map { it.preferredSubtitleLanguage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    suspend fun resumePosition(fileId: String): Long = playbackPositions.resumePosition(fileId)

    fun savePosition(fileId: String, positionMs: Long, durationMs: Long) =
        playbackPositions.save(fileId, positionMs, durationMs)

    fun setPreferredAudioLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(preferredAudioLanguage = language) }
        }
    }

    fun setPreferredSubtitleLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(preferredSubtitleLanguage = language) }
        }
    }

    /**
     * Follows the row and transfer queue, so a started download shows progress and the viewer
     * switches when it lands.
     */
    fun contentFor(file: DriveFile): StateFlow<PreviewContent> =
        contentCache.getOrPut(file.id) {
            combine(
                fileRepository.observeFile(file.id),
                transferRepository.observeActiveForFile(file.id)
            ) { latest, transfer ->
                val incoming = transfer?.takeIf { it.type.isIncoming }
                (latest ?: file) to incoming
            }
                .distinctUntilChanged()
                .flatMapLatest { (latest, incoming) ->
                    if (incoming != null) {
                        flowOf(
                            PreviewContent.DownloadProgress(
                                transferred = incoming.transferredBytes,
                                total = incoming.sizeBytes
                            )
                        )
                    } else {
                        contentResolver.resolve(latest)
                    }
                }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(5_000),
                    PreviewContent.Loading
                )
        }

    fun copyableImagePath(file: DriveFile): String? {
        if (!MimeTypes.isImage(file.mimeType)) return null
        val content = contentCache[file.id]?.value as? PreviewContent.Image ?: return null
        return (content.model as? File)?.absolutePath
    }

    fun openablePath(file: DriveFile): String? =
        file.localPath?.takeIf { File(it).isFile } ?: contentResolver.cachedPathOf(file.id)

    suspend fun externalStreamUrl(file: DriveFile): String? {
        val source = mediaSourceFactory.sourceFor(file) ?: return null
        return localStreamServer.serve(file.name, file.mimeType, source)
    }

    fun observeFile(fileId: String): Flow<DriveFile?> = flow {
        fileRepository.reconcileLocalCopies(listOf(fileId))
        emitAll(
            fileRepository.observeFile(fileId).onEach { file ->
                if (file == null || file.isTrashed) onFileGone(fileId)
            }
        )
    }

    private fun onFileGone(fileId: String) {
        if (fileId in removedHere) return
        val files = _uiState.value.files
        if (files.none { it.id == fileId }) return

        removedHere += fileId
        _mediaQueue.update { it.without(fileId) }
        notices.post(UiText.Resource(Res.string.message_file_deleted))

        val remaining = files.filterNot { it.id == fileId }
        _uiState.update { it.copy(files = remaining, closed = remaining.isEmpty()) }
    }

    val downloadPrompt = DownloadPrompt(viewModelScope, fileRepository, transferRepository)

    fun download(file: DriveFile) {
        viewModelScope.launch {
            downloadPrompt.request(listOf(file.id)) { results ->
                when (val result = results.single()) {
                    is AppResult.Success -> _messages.tryEmit(UiText.Resource(Res.string.message_download_queued))
                    is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
                }
            }
        }
    }

    fun upload(file: DriveFile) {
        viewModelScope.launch {
            when (val result = transferRepository.enqueueUpload(file.id)) {
                is AppResult.Success -> _messages.tryEmit(UiText.Resource(Res.string.message_upload_queued))
                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private val _deleteConsentRequests =
        MutableSharedFlow<DeleteConsentRequest>(extraBufferCapacity = 1)
    val deleteConsentRequests = _deleteConsentRequests.asSharedFlow()
    private var pendingLocalCopyId: String? = null

    fun freeUpSpace(file: DriveFile) {
        removeLocalCopy(file.id)
    }

    fun retryLocalCopyRemoval() {
        pendingLocalCopyId?.let(::removeLocalCopy)
    }

    private suspend fun refreshFile(fileId: String) {
        val updated = fileRepository.getFiles(listOf(fileId)).firstOrNull() ?: return
        _uiState.update { state ->
            state.copy(files = state.files.map { if (it.id == fileId) updated else it })
        }
    }

    private fun removeLocalCopy(fileId: String) {
        viewModelScope.launch {
            when (val result = fileRepository.deleteLocalCopy(listOf(fileId))) {
                is AppResult.Success -> {
                    val consent = result.value.consentRequest

                    if (consent != null) {
                        pendingLocalCopyId = fileId
                        _deleteConsentRequests.tryEmit(consent)
                    } else {
                        pendingLocalCopyId = null
                        val kept = result.value.keptOffline
                        _messages.tryEmit(
                            when {
                                result.value.deletedCount > 0 ->
                                    UiText.Resource(Res.string.preview_local_copy_removed)

                                kept > 0 ->
                                    UiText.PluralResource(Res.plurals.files_kept_offline_copies, kept, kept)

                                else -> UiText.Resource(Res.string.preview_nothing_to_remove)
                            }
                        )
                    }

                    refreshFile(fileId)
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun setFavorite(file: DriveFile, favorite: Boolean) {
        viewModelScope.launch {
            fileRepository.setFilesFavorite(listOf(file.id), favorite)
            refreshFile(file.id)
            _messages.tryEmit(
                if (favorite) UiText.Resource(Res.string.preview_added_favorites) else UiText.Resource(
                    Res.string.preview_removed_favorites
                )
            )
        }
    }

    fun setHidden(file: DriveFile, hidden: Boolean) {
        viewModelScope.launch {
            fileRepository.setFilesHidden(listOf(file.id), hidden)
            refreshFile(file.id)
            _messages.tryEmit(
                if (hidden) UiText.Resource(Res.string.preview_hidden) else UiText.Resource(
                    Res.string.preview_unhidden
                )
            )
        }
    }

    fun setArchived(file: DriveFile, archived: Boolean) {
        viewModelScope.launch {
            fileRepository.setFilesArchived(listOf(file.id), archived)
            refreshFile(file.id)
            _messages.tryEmit(
                if (archived) UiText.Resource(Res.string.preview_archived) else UiText.Resource(
                    Res.string.preview_unarchived
                )
            )
        }
    }

    fun rename(file: DriveFile, newName: String) {
        viewModelScope.launch {
            when (val result = fileRepository.renameFile(file.id, newName)) {
                is AppResult.Success -> {
                    refreshFile(file.id)
                    _messages.tryEmit(UiText.Resource(Res.string.message_renamed))
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun move(file: DriveFile, targetFolderId: String?) =
        finishAfterClose(file.id) { fileActions.move(file.id, targetFolderId) }

    fun copy(file: DriveFile, targetFolderId: String?) =
        finishAfterClose(file.id) { fileActions.copy(file.id, targetFolderId) }

    fun setAvailableOffline(file: DriveFile, available: Boolean) =
        finishAfterClose(file.id) { fileActions.setAvailableOffline(file.id, available) }

    private fun finishAfterClose(fileId: String, action: suspend () -> UiText?) {
        viewModelScope.launch {
            val preview = this

            withContext(NonCancellable) {
                val message = action()
                refreshFile(fileId)

                when {
                    message == null -> Unit
                    preview.isActive -> _messages.tryEmit(message)
                    else -> notices.post(message)
                }
            }
        }
    }

    suspend fun childFolders(parentId: String?): List<DriveFolder> = fileActions.childFolders(parentId)

    suspend fun findFolders(query: String): List<List<DriveFolder>> = fileActions.findFolders(query)

    suspend fun createFolderIn(parentId: String?, name: String): Boolean {
        val failure = fileActions.createFolder(parentId, name)
        failure?.let { _messages.tryEmit(it) }

        return failure == null
    }

    fun explainShareNeedsLocalCopy() {
        _messages.tryEmit(UiText.Resource(Res.string.files_share_needs_local))
    }

    fun moveToTrash(file: DriveFile) {
        removedHere += file.id
        _mediaQueue.update { it.without(file.id) }

        viewModelScope.launch {
            trashRepository.moveFilesToTrash(listOf(file.id))
            _messages.tryEmit(UiText.Resource(Res.string.message_moved_to_trash))

            val remaining = _uiState.value.files.filterNot { it.id == file.id }
            if (remaining.isEmpty()) {
                _uiState.update { it.copy(closed = true) }
            } else {
                _uiState.update { it.copy(files = remaining) }
            }
        }
    }

    val textScale: StateFlow<Float> = settingsRepository.preferences
        .map { it.textPreviewScale }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1f)

    fun setTextScale(scale: Float) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(textPreviewScale = scale) }
        }
    }

    private val linkCache = mutableMapOf<String, LinkMetadata?>()

    suspend fun linkPreview(url: String): LinkMetadata? {
        if (linkCache.containsKey(url)) return linkCache[url]
        return fileRepository.linkPreview(url).also { linkCache[url] = it }
    }

    fun showInfo(file: DriveFile) {
        viewModelScope.launch {
            val latest = fileRepository.getFile(file.id) ?: file
            _infoTarget.value = FileInfoTarget(latest, fileRepository.folderPathOf(latest.folderId))
        }
    }

    fun dismissInfo() = _infoTarget.update { null }

    companion object {
        private const val PAGE_WINDOW = 100
        private const val PAGE_MARGIN = 20
        private const val CONTENT_KEPT = 5
        private val MEDIA_CATEGORIES = listOf(FileCategory.VIDEO, FileCategory.AUDIO)
    }
}
