package com.drdisagree.teledrive.presentation.gallery

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.DeleteConsentRequest
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.GalleryDay
import com.drdisagree.teledrive.domain.model.GalleryEntry
import com.drdisagree.teledrive.domain.model.MediaAlbum
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.collection.CollectionGalleryRoute
import com.drdisagree.teledrive.presentation.common.ListPosition
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.folderPathOf
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.presentation.components.GridZoomLevel
import com.drdisagree.teledrive.presentation.components.MAX_GRID_COLUMNS
import com.drdisagree.teledrive.presentation.components.MIN_GRID_COLUMNS
import com.drdisagree.teledrive.presentation.components.ALBUM_SORT_FIELDS
import com.drdisagree.teledrive.presentation.components.FileInfoTarget
import com.drdisagree.teledrive.presentation.components.GALLERY_SORT_FIELDS
import com.drdisagree.teledrive.presentation.components.SelectionCapabilities
import com.drdisagree.teledrive.presentation.components.zoomedIn
import com.drdisagree.teledrive.presentation.components.zoomedOut
import com.drdisagree.teledrive.presentation.downloads.DownloadPrompt
import com.drdisagree.teledrive.presentation.files.CutItems
import com.drdisagree.teledrive.presentation.files.FileClipboard
import com.drdisagree.teledrive.presentation.files.findFolders
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.presentation.preview.PreviewSequence
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_copied_all
import com.drdisagree.teledrive.resources.files_copied_partial
import com.drdisagree.teledrive.resources.files_cut_count
import com.drdisagree.teledrive.resources.files_kept_offline_copies
import com.drdisagree.teledrive.resources.files_queued_for_download
import com.drdisagree.teledrive.resources.files_removed_local_copies
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val transferRepository: TransferRepository,
    private val settingsRepository: SettingsRepository,
    private val syncRepository: SyncRepository,
    private val makeAvailableOffline: MakeAvailableOfflineUseCase,
    private val clipboard: FileClipboard
) : ViewModel() {

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private fun report(error: AppError) {
        _messages.tryEmit(error.toUiText())
    }

    private fun AppResult<*>.reportFailure() {
        if (this is AppResult.Failure) report(error)
    }

    private val collectionRoute = if (savedStateHandle.contains("overview")) {
        savedStateHandle.toRoute<CollectionGalleryRoute>()
    } else null

    private val route = if (collectionRoute == null && savedStateHandle.contains("title")) {
        savedStateHandle.toRoute<Route.GalleryAlbum>()
    } else null

    private val albumFolderId = collectionRoute?.folderId ?: route?.folderId
    val archived = collectionRoute?.archived == true
    val hidden = collectionRoute != null && !archived
    val inCollection = collectionRoute != null
    private val favorites = route?.favorites == true
    private val isAlbumView = route != null || collectionRoute?.overview == false

    private val tab = MutableStateFlow(GalleryTab.ALL)
    private val ownSort = route != null || collectionRoute != null

    private val sort = combine(
        settingsRepository.preferences.map { it.gallerySortField to it.gallerySortDirection },
        savedStateHandle.getStateFlow<String?>(LOCAL_SORT_FIELD, null),
        savedStateHandle.getStateFlow<String?>(LOCAL_SORT_DIRECTION, null)
    ) { global, field, direction ->
        val (chosen, order) = if (field != null && direction != null) {
            FileSortField.valueOf(field) to SortDirection.valueOf(direction)
        } else {
            global
        }

        if (chosen in GALLERY_SORT_FIELDS) chosen to order else FileSortField.DATE_TAKEN to order
    }.distinctUntilChanged()

    val listPosition = ListPosition(savedStateHandle)

    private val selection = MutableStateFlow<Set<String>>(emptySet())
    private var rangeBase: Set<String>? = null
    private val _allSelected = MutableStateFlow(false)
    private val _clickSelection = MutableStateFlow(false)
    val clickSelection: StateFlow<Boolean> = _clickSelection.asStateFlow()
    val allSelected: StateFlow<Boolean> = _allSelected.asStateFlow()

    private val spec: Flow<FileQuerySpec> = combine(
        tab,
        sort,
        settingsRepository.preferences
    ) { currentTab, (field, direction), _ ->
        FileQuerySpec(
            folderId = albumFolderId,
            filterByFolder = isAlbumView && !favorites,
            categories = when (currentTab) {
                GalleryTab.PHOTOS -> listOf(FileCategory.IMAGE)
                GalleryTab.VIDEOS -> listOf(FileCategory.VIDEO)
                else -> listOf(FileCategory.IMAGE, FileCategory.VIDEO)
            },
            favoritesOnly = favorites,
            hiddenOnly = hidden,
            archivedOnly = archived,
            showHidden = hidden,
            showArchived = archived,
            sortField = field,
            sortDirection = direction
        )
    }.distinctUntilChanged()

    private val albumSort = settingsRepository.preferences
        .map { prefs ->
            val field = prefs.albumSortField.takeIf { it in ALBUM_SORT_FIELDS } ?: FileSortField.DATE_TAKEN
            field to prefs.albumSortDirection
        }
        .distinctUntilChanged()

    private val albums: Flow<List<MediaAlbum>> = albumSort
        .flatMapLatest { (field, direction) ->
            if (isAlbumView) flowOf(emptyList())
            else if (hidden) fileRepository.observeHiddenAlbums(field, direction)
            else if (archived) fileRepository.observeArchivedAlbums(field, direction)
            else combine(
                fileRepository.observeFavoritesAlbum(field),
                fileRepository.observeAlbums(field, direction)
            ) { favoritesAlbum, folders -> listOfNotNull(favoritesAlbum) + folders }
        }

    val previewSequence: StateFlow<PreviewSequence?> = spec.map { query ->
        PreviewSequence(
            favoritesOnly = query.favoritesOnly,
            hiddenOnly = query.hiddenOnly,
            archivedOnly = query.archivedOnly,
            folderId = query.folderId,
            filterByFolder = query.filterByFolder,
            categories = query.categories,
            sortField = query.sortField,
            sortDirection = query.sortDirection
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val pagedMedia: Flow<PagingData<GalleryListItem>> = spec
        .flatMapLatest { current ->
            pagedItems(current)
        }
        .cachedIn(viewModelScope)

    private val selectionCapabilities: Flow<Pair<Set<String>, SelectionCapabilities>> = selection
        .flatMapLatest { ids ->
            if (inCollection && ids.isNotEmpty()) {
                spec.flatMapLatest { fileRepository.observeFiles(it) }.map { media ->
                    val selected = media.filter { it.id in ids }
                    val valid = selected.map { it.id }.toSet()
                    if (valid != ids) selection.compareAndSet(ids, valid)
                    valid to SelectionCapabilities.of(selected)
                }
            } else {
                flow {
                    emit(ids to SelectionCapabilities.of(fileRepository.getFiles(ids.toList())))
                }
            }
        }

    val uiState: StateFlow<GalleryUiState> = combine(
        tab,
        sort,
        selectionCapabilities,
        settingsRepository.preferences
            .map { it.galleryGridSize to it.albumGridSize }
            .distinctUntilChanged(),
        combine(
            albums,
            settingsRepository.preferences.map { it.galleryViewMode }.distinctUntilChanged(),
            albumSort
        ) { albumList, mode, order -> Triple(albumList, mode, order) }
    ) { currentTab, (field, direction), selectionState, sizes, extras ->
        val (selected, capabilities) = selectionState
        val (albumList, mode, albumOrder) = extras
        val (gridSize, albumGridSize) = sizes

        GalleryUiState(
            tab = currentTab,
            albums = albumList,
            albumTitle = collectionRoute?.title ?: route?.title,
            viewMode = mode,
            isAlbumView = isAlbumView,
            gridSize = gridSize,
            albumGridSize = albumGridSize,
            sortField = field,
            sortDirection = direction,
            albumSortField = albumOrder.first,
            albumSortDirection = albumOrder.second,
            selection = selected,
            capabilities = capabilities,
            loaded = true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GalleryUiState())

    val days: StateFlow<List<GalleryDay>> = spec
        .flatMapLatest { current ->
            if (current.isDated()) fileRepository.galleryDays(current) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun FileQuerySpec.isDated(): Boolean =
        sortField == FileSortField.DATE_TAKEN || sortField == FileSortField.DATE_ADDED

    private fun pagedItems(spec: FileQuerySpec): Flow<PagingData<GalleryListItem>> {
        val scope = spec.categories.joinToString("+") { it.name }

        if (!spec.isDated()) {
            return fileRepository.pagedFiles(spec).map { data ->
                data.map<DriveFile, GalleryListItem> { GalleryListItem.Media(it, scope) }
            }
        }

        return fileRepository.pagedGallery(spec).map { data ->
            data.map { entry ->
                when (entry) {
                    is GalleryEntry.Day -> GalleryListItem.DayHeader(entry.dayStartMillis, scope)
                    is GalleryEntry.Item -> GalleryListItem.Media(entry.file, scope)
                }
            }
        }
    }

    private fun timestampFor(file: DriveFile, sortField: FileSortField): Long =
        if (sortField == FileSortField.DATE_ADDED) file.addedAt else file.createdAt

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    fun refresh() {
        if (_refreshing.value) return

        _refreshing.update { true }
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            syncRepository.fullResync()
            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed < MIN_REFRESH_VISIBLE_MS) delay((MIN_REFRESH_VISIBLE_MS - elapsed).milliseconds)
            _refreshing.update { false }
        }
    }

    fun setTab(value: GalleryTab) {
        clearSelection()
        tab.update { value }
    }

    fun setSort(field: FileSortField, direction: SortDirection) {
        if (ownSort) {
            savedStateHandle[LOCAL_SORT_FIELD] = field.name
            savedStateHandle[LOCAL_SORT_DIRECTION] = direction.name
            return
        }

        viewModelScope.launch {
            settingsRepository.update {
                it.copy(gallerySortField = field, gallerySortDirection = direction)
            }
        }
    }

    fun setAlbumSort(field: FileSortField, direction: SortDirection) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(albumSortField = field, albumSortDirection = direction) }
        }
    }

    fun zoomIn() = applyZoom(GridZoomLevel::zoomedIn)

    fun zoomOut() = applyZoom(GridZoomLevel::zoomedOut)

    fun zoomAlbumsIn() = stepAlbumColumns(-1)

    fun zoomAlbumsOut() = stepAlbumColumns(1)

    private fun stepAlbumColumns(step: Int) {
        viewModelScope.launch {
            settingsRepository.update { prefs ->
                prefs.copy(
                    albumGridSize = (prefs.albumGridSize + step)
                        .coerceIn(MIN_GRID_COLUMNS, MAX_GRID_COLUMNS)
                )
            }
        }
    }

    private fun applyZoom(transform: (GridZoomLevel) -> GridZoomLevel) {
        viewModelScope.launch {
            settingsRepository.update { prefs ->
                val next = transform(GridZoomLevel(prefs.galleryViewMode, prefs.galleryGridSize))
                prefs.copy(galleryViewMode = next.viewMode, galleryGridSize = next.gridSize)
            }
        }
    }

    fun toggleSelection(id: String) {
        _allSelected.update { false }
        _clickSelection.update { false }
        selection.update { if (id in it) it - id else it + id }
    }

    fun clearSelection() {
        _allSelected.update { false }
        selection.update { emptySet() }
    }

    fun hasSelection(): Boolean = selection.value.isNotEmpty()

    fun selectAll() {
        viewModelScope.launch {
            selection.update { fileRepository.fileIds(spec.first()).toSet() }
            _allSelected.update { true }
            _clickSelection.update { false }
        }
    }

    fun selectOnly(id: String, byClick: Boolean) {
        _allSelected.update { false }
        _clickSelection.update { byClick }
        selection.update { setOf(id) }
    }

    fun selectRange(ids: List<String>) {
        _allSelected.update { false }
        _clickSelection.update { false }
        selection.update { ids.toSet() }
    }

    fun startRangeSelection() {
        rangeBase = selection.value
    }

    fun extendRangeSelection(ids: List<String>) {
        val base = rangeBase ?: return
        _allSelected.update { false }
        _clickSelection.update { false }
        selection.update { base + ids }
    }

    fun endRangeSelection() {
        rangeBase = null
    }

    suspend fun childFolders(parentId: String?): List<DriveFolder> =
        fileRepository.observeFolders(parentId, showHidden = true, showArchived = true).first()

    suspend fun findFolders(query: String): List<List<DriveFolder>> = fileRepository.findFolders(query)

    suspend fun createFolderIn(parentId: String?, name: String): Boolean =
        when (val result = fileRepository.createFolder(parentId, name)) {
            is AppResult.Success -> true
            is AppResult.Failure -> {
                report(result.error)
                false
            }
        }

    fun moveSelected(targetFolderId: String?) {
        val ids = selection.value.toList()
        clearSelection()
        if (ids.isEmpty()) return
        viewModelScope.launch { fileRepository.moveFiles(ids, targetFolderId).reportFailure() }
    }

    fun copySelected(targetFolderId: String?) {
        val ids = selection.value.toList()
        clearSelection()
        if (ids.isEmpty()) return

        viewModelScope.launch {
            when (val result = fileRepository.copyFiles(ids, targetFolderId)) {
                is AppResult.Success -> _messages.tryEmit(
                    if (result.value == ids.size) {
                        UiText.PluralResource(Res.plurals.files_copied_all, result.value, result.value)
                    } else {
                        UiText.PluralResource(Res.plurals.files_copied_partial, ids.size, result.value, ids.size)
                    }
                )

                is AppResult.Failure -> report(result.error)
            }
        }
    }

    fun cutSelected() {
        val ids = selection.value.toList()
        if (ids.isEmpty()) return

        clearSelection()
        clipboard.cut(CutItems(ids, emptyList()))
        _messages.tryEmit(UiText.Resource(Res.string.files_cut_count, ids.size))
    }

    fun trashSelected() {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { trashRepository.moveFilesToTrash(ids).reportFailure() }
    }

    val downloadPrompt = DownloadPrompt(viewModelScope, fileRepository, transferRepository)

    fun downloadSelected() {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch {
            downloadPrompt.request(ids) { results -> results.forEach { it.reportFailure() } }
        }
    }

    fun uploadSelected() {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch {
            ids.forEach { transferRepository.enqueueUpload(it).reportFailure() }
        }
    }

    private val _deleteConsentRequests =
        MutableSharedFlow<DeleteConsentRequest>(extraBufferCapacity = 1)
    val deleteConsentRequests = _deleteConsentRequests.asSharedFlow()

    private var pendingLocalCopyIds: List<String> = emptyList()

    fun deleteLocalCopies() {
        val ids = selection.value.toList()
        clearSelection()
        removeLocalCopies(ids)
    }

    fun retryLocalCopyRemoval() {
        removeLocalCopies(pendingLocalCopyIds)
    }

    private fun removeLocalCopies(ids: List<String>) {
        if (ids.isEmpty()) return

        viewModelScope.launch {
            when (val result = withContext(Dispatchers.IO) { fileRepository.deleteLocalCopy(ids) }) {
                is AppResult.Success -> {
                    val consent = result.value.consentRequest
                    if (consent != null) {
                        pendingLocalCopyIds = ids
                        _deleteConsentRequests.tryEmit(consent)
                    } else {
                        pendingLocalCopyIds = emptyList()
                        val removed = result.value.deletedCount
                        val kept = result.value.keptOffline
                        _messages.tryEmit(
                            if (kept > 0 && removed == 0) {
                                UiText.PluralResource(Res.plurals.files_kept_offline_copies, kept, kept)
                            } else {
                                UiText.PluralResource(Res.plurals.files_removed_local_copies, removed, removed)
                            }
                        )
                    }
                }

                is AppResult.Failure -> report(result.error)
            }
        }
    }

    private val _renameTarget = MutableStateFlow<DriveFile?>(null)
    val renameTarget: StateFlow<DriveFile?> = _renameTarget.asStateFlow()

    fun requestRenameSelected() {
        requestRename(selection.value.singleOrNull() ?: return)
    }

    fun requestRename(id: String) {
        viewModelScope.launch { _renameTarget.value = fileRepository.getFile(id) }
    }

    private val _fileInfo = MutableStateFlow<FileInfoTarget?>(null)
    val fileInfo: StateFlow<FileInfoTarget?> = _fileInfo.asStateFlow()

    fun showInfoForSelection() {
        val id = selection.value.singleOrNull() ?: return

        viewModelScope.launch {
            _fileInfo.value = fileRepository.getFile(id)?.let { file ->
                FileInfoTarget(file, fileRepository.folderPathOf(file.folderId))
            }

            clearSelection()
        }
    }

    fun dismissFileInfo() {
        _fileInfo.value = null
    }

    private val _albumFolder = MutableStateFlow<DriveFolder?>(null)
    val albumFolder: StateFlow<DriveFolder?> = _albumFolder.asStateFlow()

    private val _albumRename = MutableStateFlow<DriveFolder?>(null)
    val albumRename: StateFlow<DriveFolder?> = _albumRename.asStateFlow()

    private val _albumInfo = MutableStateFlow<DriveFolder?>(null)
    val albumInfo: StateFlow<DriveFolder?> = _albumInfo.asStateFlow()

    fun openAlbumMenu(folderId: String) {
        if (inCollection) return
        viewModelScope.launch { _albumFolder.value = fileRepository.getFolder(folderId) }
    }

    fun dismissAlbumMenu() {
        _albumFolder.value = null
    }

    fun downloadAlbum(folderId: String) {
        viewModelScope.launch {
            val ids = fileRepository.fileIdsInTree(folderId)
            downloadPrompt.request(ids) { results ->
                results.forEach { it.reportFailure() }

                if (results.isNotEmpty()) {
                    _messages.tryEmit(UiText.Resource(Res.string.files_queued_for_download, results.size))
                }
            }
        }
    }

    fun setAlbumFavorite(folderId: String, favorite: Boolean) {
        viewModelScope.launch { fileRepository.setFolderFavorite(folderId, favorite) }
    }

    fun setAlbumAvailableOffline(folderId: String, available: Boolean) {
        viewModelScope.launch {
            val queued = makeAvailableOffline(emptyList(), listOf(folderId), available)
            if (queued > 0) {
                _messages.tryEmit(UiText.Resource(Res.string.files_queued_for_download, queued))
            }
        }
    }

    fun setAlbumHidden(folderId: String, hidden: Boolean) {
        viewModelScope.launch { fileRepository.setFolderHidden(folderId, hidden) }
    }

    fun setAlbumArchived(folderId: String, archived: Boolean) {
        viewModelScope.launch { fileRepository.setFolderArchived(folderId, archived) }
    }

    fun requestAlbumRename(folder: DriveFolder) {
        _albumRename.value = folder
    }

    fun dismissAlbumRename() {
        _albumRename.value = null
    }

    fun confirmAlbumRename(newName: String) {
        val folder = _albumRename.value ?: return
        _albumRename.value = null
        viewModelScope.launch { fileRepository.renameFolder(folder.id, newName).reportFailure() }
    }

    fun trashAlbum(folderId: String) {
        viewModelScope.launch { trashRepository.moveFolderToTrash(folderId).reportFailure() }
    }

    fun showAlbumInfo(folder: DriveFolder) {
        viewModelScope.launch {
            _albumInfo.value = folder.copy(sizeBytes = fileRepository.folderSize(folder.id))
        }
    }

    fun dismissAlbumInfo() {
        _albumInfo.value = null
    }

    fun dismissRename() {
        _renameTarget.value = null
    }

    fun confirmRename(newName: String) {
        val target = _renameTarget.value ?: return
        _renameTarget.value = null
        clearSelection()
        viewModelScope.launch { fileRepository.renameFile(target.id, newName).reportFailure() }
    }

    fun favoriteSelected(favorite: Boolean) {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { fileRepository.setFilesFavorite(ids, favorite) }
    }

    fun setSelectedAvailableOffline(available: Boolean) {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch {
            val queued = makeAvailableOffline(ids, available = available)
            if (queued > 0) {
                _messages.tryEmit(UiText.Resource(Res.string.files_queued_for_download, queued))
            }
        }
    }

    fun hideSelected(hidden: Boolean) {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { fileRepository.setFilesHidden(ids, hidden) }
    }

    fun archiveSelected(archived: Boolean) {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { fileRepository.setFilesArchived(ids, archived) }
    }

    companion object {
        private const val MIN_REFRESH_VISIBLE_MS = 700L
        private const val LOCAL_SORT_FIELD = "localSortField"
        private const val LOCAL_SORT_DIRECTION = "localSortDirection"
    }
}
