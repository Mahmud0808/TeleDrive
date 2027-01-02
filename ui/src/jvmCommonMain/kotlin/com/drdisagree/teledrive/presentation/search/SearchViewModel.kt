package com.drdisagree.teledrive.presentation.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.DeleteConsentRequest
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.UserNotices
import com.drdisagree.teledrive.presentation.common.folderPathOf
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.presentation.components.FileInfoTarget
import com.drdisagree.teledrive.presentation.downloads.DownloadPrompt
import com.drdisagree.teledrive.presentation.files.FolderMenu
import com.drdisagree.teledrive.presentation.files.RenameTarget
import com.drdisagree.teledrive.presentation.files.ShareRequest
import com.drdisagree.teledrive.presentation.files.findFolders
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_copied_all
import com.drdisagree.teledrive.resources.files_copied_partial
import com.drdisagree.teledrive.resources.files_kept_offline_copies
import com.drdisagree.teledrive.resources.files_removed_local_copies
import com.drdisagree.teledrive.resources.files_share_needs_local
import com.drdisagree.teledrive.resources.message_moved_count
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/** Queries only the local index; nothing remote happens while typing. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModel(
    savedStateHandle: SavedStateHandle,
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val transferRepository: TransferRepository,
    private val makeAvailableOffline: MakeAvailableOfflineUseCase,
    private val notices: UserNotices
) : ViewModel() {

    private val selection = MutableStateFlow<Set<String>>(emptySet())
    private val _clickSelection = MutableStateFlow(false)
    val clickSelection: StateFlow<Boolean> = _clickSelection.asStateFlow()

    private val route = savedStateHandle.toRoute<Route.Search>()
    private val query = MutableStateFlow("")

    private val filters = MutableStateFlow(
        SearchFilters(
            category = route.category
                ?.let { name -> FileCategory.entries.firstOrNull { it.name == name } }
        )
    )

    private val scoped = MutableStateFlow(route.folderId != null)
    private val scopePath = route.folderId
        ?.let { fileRepository.observeFolderPath(it) }
        ?: flowOf(emptyList())

    private val scope = combine(scoped, scopePath) { on, path ->
        path.lastOrNull()?.takeIf { on }?.let { SearchScope(it.id, path.any { folder -> folder.isHidden }) }
    }.distinctUntilChanged()

    private val searchSpec: Flow<FileQuerySpec?> = combine(
        query.debounce(250.milliseconds).distinctUntilChanged(),
        filters,
        scope
    ) { text, filterValues, searchScope ->
        if (text.isBlank() && filterValues.category == null &&
            !filterValues.backedUpOnly && !filterValues.notBackedUpOnly &&
            filterValues.minSizeMb == null
        ) {
            null
        } else {
            FileQuerySpec(
                nameQuery = text.takeIf { it.isNotBlank() },
                categories = filterValues.category?.let { listOf(it) } ?: emptyList(),
                backedUpOnly = filterValues.backedUpOnly,
                notBackedUpOnly = filterValues.notBackedUpOnly,
                minSizeBytes = filterValues.minSizeMb?.let { it.toLong() * 1024 * 1024 },
                underFolderId = searchScope?.folderId,
                showHidden = searchScope?.hidden == true,
                showArchived = true,
                sortField = filterValues.sortField,
                sortDirection = filterValues.sortDirection
            )
        }
    }.distinctUntilChanged()

    val pagedResults: Flow<PagingData<DriveFile>> = searchSpec
        .flatMapLatest { spec -> spec?.let(fileRepository::pagedFiles) ?: flowOf(PagingData.empty()) }
        .cachedIn(viewModelScope)

    private val selectedFiles: Flow<List<DriveFile>> = selection.flatMapLatest { ids ->
        fileRepository.observeFilesByIds(ids.toList())
    }

    private val folderResults = combine(
        query.debounce(250.milliseconds).distinctUntilChanged(),
        filters,
        scope
    ) { text, filterValues, searchScope -> Triple(text, filterValues, searchScope) }
        .flatMapLatest { (text, filterValues, searchScope) ->
            val fileOnlyFilterActive = filterValues.category != null ||
                    filterValues.backedUpOnly ||
                    filterValues.notBackedUpOnly ||
                    filterValues.minSizeMb != null

            if (text.isBlank() || fileOnlyFilterActive) {
                flowOf(emptyList())
            } else {
                fileRepository.searchFolders(
                    text,
                    showHidden = searchScope?.hidden == true,
                    showArchived = true,
                    underFolderId = searchScope?.folderId
                )
            }
        }

    private val base: Flow<SearchUiState> = combine(
        query,
        filters,
        folderResults,
        fileRepository.observeArchivedTreeIds()
    ) { text, filterValues, folderList, archivedFolderIds ->
        SearchUiState(
            query = text,
            filters = filterValues,
            folders = folderList,
            archivedFolderIds = archivedFolderIds,
            searched = text.isNotBlank() || filterValues != SearchFilters()
        )
    }

    val uiState: StateFlow<SearchUiState> = combine(
        base,
        combine(selection, selectedFiles) { selected, files -> selected to files },
        scoped,
        scopePath
    ) { state, (selected, files), isScoped, path ->
        state.copy(
            selection = selected,
            selectedFiles = files.filter { it.id in selected },
            scopeName = path.lastOrNull()?.name,
            scoped = isScoped
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun toggleSelection(id: String) {
        _clickSelection.update { false }
        selection.update { current -> if (id in current) current - id else current + id }
    }

    fun clearSelection() {
        selection.update { emptySet() }
        folderMenu.dismiss()
    }

    fun selectOnly(id: String, byClick: Boolean) {
        _clickSelection.update { byClick }
        selection.update { setOf(id) }
    }

    fun selectRange(ids: List<String>) {
        _clickSelection.update { false }
        selection.update { ids.toSet() }
    }

    fun selectAll() {
        _clickSelection.update { false }
        viewModelScope.launch {
            val spec = searchSpec.first() ?: return@launch
            selection.value = fileRepository.fileIds(spec).toSet()
        }
    }

    val downloadPrompt = DownloadPrompt(viewModelScope, fileRepository, transferRepository)

    val folderMenu = FolderMenu(
        scope = viewModelScope,
        fileRepository = fileRepository,
        trashRepository = trashRepository,
        makeAvailableOffline = makeAvailableOffline,
        downloadPrompt = downloadPrompt,
        notify = notices::post
    )

    fun downloadSelected() {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { downloadPrompt.request(ids) }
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

                        notices.post(
                            if (kept > 0 && removed == 0) {
                                UiText.PluralResource(Res.plurals.files_kept_offline_copies, kept, kept)
                            } else {
                                UiText.PluralResource(Res.plurals.files_removed_local_copies, removed, removed)
                            }
                        )
                    }
                }

                is AppResult.Failure -> notices.post(result.error.toUiText())
            }
        }
    }

    private val _shareRequests = MutableSharedFlow<ShareRequest>(extraBufferCapacity = 2)
    val shareRequests = _shareRequests.asSharedFlow()

    private val _renameTarget = MutableStateFlow<RenameTarget?>(null)
    val renameTarget: StateFlow<RenameTarget?> = _renameTarget.asStateFlow()

    private val _infoTarget = MutableStateFlow<FileInfoTarget?>(null)
    val infoTarget: StateFlow<FileInfoTarget?> = _infoTarget.asStateFlow()

    fun favoriteSelected(favorite: Boolean) {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { fileRepository.setFilesFavorite(ids, favorite) }
    }

    fun hideSelected() {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { fileRepository.setFilesHidden(ids, true) }
    }

    fun archiveSelected(archived: Boolean) {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { fileRepository.setFilesArchived(ids, archived) }
    }

    fun moveSelected(targetFolderId: String?) {
        val ids = selection.value.toList()
        clearSelection()

        viewModelScope.launch {
            when (val result = fileRepository.moveFiles(ids, targetFolderId)) {
                is AppResult.Success ->
                    notices.post(UiText.PluralResource(Res.plurals.message_moved_count, ids.size, ids.size))

                is AppResult.Failure -> notices.post(result.error.toUiText())
            }
        }
    }

    fun copySelected(targetFolderId: String?) {
        val ids = selection.value.toList()
        clearSelection()

        viewModelScope.launch {
            when (val result = fileRepository.copyFiles(ids, targetFolderId)) {
                is AppResult.Success -> notices.post(
                    if (result.value == ids.size) {
                        UiText.PluralResource(Res.plurals.files_copied_all, result.value, result.value)
                    } else {
                        UiText.PluralResource(Res.plurals.files_copied_partial, ids.size, result.value, ids.size)
                    }
                )

                is AppResult.Failure -> notices.post(result.error.toUiText())
            }
        }
    }

    fun shareSelected() {
        val files = uiState.value.selectedFiles
        if (files.isEmpty()) return

        clearSelection()

        val paths = files.mapNotNull { it.localPath }
        if (paths.size < files.size) {
            notices.post(UiText.Resource(Res.string.files_share_needs_local))
        }

        if (paths.isEmpty()) return

        val mimeType = files.map { it.mimeType }.distinct().singleOrNull() ?: "*/*"
        _shareRequests.tryEmit(ShareRequest(paths, mimeType))
    }

    fun requestRenameSelected() {
        val file = uiState.value.selectedFiles.singleOrNull() ?: return
        _renameTarget.value = RenameTarget(file.id, file.name, isFolder = false)
    }

    fun dismissRename() {
        _renameTarget.value = null
    }

    fun confirmRename(newName: String) {
        val target = _renameTarget.value ?: return
        _renameTarget.value = null
        clearSelection()

        viewModelScope.launch {
            val result = fileRepository.renameFile(target.id, newName)
            if (result is AppResult.Failure) notices.post(result.error.toUiText())
        }
    }

    fun showInfoForSelection() {
        val file = uiState.value.selectedFiles.singleOrNull() ?: return
        clearSelection()
        viewModelScope.launch {
            _infoTarget.value = FileInfoTarget(file, fileRepository.folderPathOf(file.folderId))
        }
    }

    fun dismissInfo() {
        _infoTarget.value = null
    }

    suspend fun childFolders(parentId: String?): List<DriveFolder> =
        fileRepository.observeFolders(parentId, showHidden = true, showArchived = true).first()

    suspend fun findFolders(query: String): List<List<DriveFolder>> = fileRepository.findFolders(query)

    suspend fun createFolderIn(parentId: String?, name: String): Boolean =
        when (val result = fileRepository.createFolder(parentId, name)) {
            is AppResult.Success -> true
            is AppResult.Failure -> {
                notices.post(result.error.toUiText())
                false
            }
        }

    fun setSelectedAvailableOffline(available: Boolean) {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch { makeAvailableOffline(ids, available = available) }
    }

    fun trashSelected() {
        val ids = selection.value.toList()
        clearSelection()
        viewModelScope.launch {
            withContext(NonCancellable) { trashRepository.moveFilesToTrash(ids) }
        }
    }

    fun setQuery(value: String) {
        if (query.value != value) clearSelection()
        query.update { value }
    }

    fun toggleScope() {
        clearSelection()
        scoped.update { !it }
    }

    fun setCategory(category: FileCategory?) = updateFilters { it.copy(category = category) }

    fun setBackedUpOnly(value: Boolean) = updateFilters {
        it.copy(backedUpOnly = value, notBackedUpOnly = if (value) false else it.notBackedUpOnly)
    }

    fun setNotBackedUpOnly(value: Boolean) = updateFilters {
        it.copy(notBackedUpOnly = value, backedUpOnly = if (value) false else it.backedUpOnly)
    }

    private fun updateFilters(transform: (SearchFilters) -> SearchFilters) {
        val updated = transform(filters.value)
        if (updated != filters.value) clearSelection()
        filters.value = updated
    }

    fun setSort(field: FileSortField, direction: SortDirection) = filters.update {
        it.copy(sortField = field, sortDirection = direction)
    }
}
