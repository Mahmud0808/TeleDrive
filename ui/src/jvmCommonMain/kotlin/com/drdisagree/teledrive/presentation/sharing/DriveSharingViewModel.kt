package com.drdisagree.teledrive.presentation.sharing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.domain.model.InviteOutcome
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.DriveSharingRepository
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.sharing_added
import com.drdisagree.teledrive.resources.sharing_already_added
import com.drdisagree.teledrive.resources.sharing_not_allowed
import com.drdisagree.teledrive.resources.sharing_not_found
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DriveSharingViewModel(
    savedStateHandle: SavedStateHandle,
    private val sharing: DriveSharingRepository,
    private val channelRepository: ChannelRepository
) : ViewModel() {

    private val chatId = savedStateHandle.toRoute<Route.DriveSharing>().chatId

    private val _uiState = MutableStateFlow(DriveSharingUiState())
    val uiState: StateFlow<DriveSharingUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            val drive = channelRepository.observeChannels().first().firstOrNull { it.chatId == chatId }
            _uiState.update { it.copy(driveName = drive?.displayName.orEmpty()) }
        }

        viewModelScope.launch { load() }
    }

    fun setQuery(query: String) = _uiState.update { it.copy(query = query) }

    fun refresh() {
        if (_uiState.value.refreshing || _uiState.value.loading) return

        _uiState.update { it.copy(refreshing = true, loading = it.error != null, error = null) }
        viewModelScope.launch { load() }
    }

    fun add() {
        val query = _uiState.value.query
        if (!_uiState.value.canAdd) return

        _uiState.update { it.copy(adding = true) }
        viewModelScope.launch {
            val result = sharing.invite(chatId, query)
            _uiState.update { state ->
                val added = result is AppResult.Success && result.value == InviteOutcome.ADDED
                state.copy(adding = false, query = if (added) "" else state.query)
            }

            when (result) {
                is AppResult.Success -> {
                    _messages.tryEmit(UiText.Resource(result.value.message()))
                    if (result.value == InviteOutcome.ADDED) load()
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun createLink() {
        if (_uiState.value.creatingLink) return

        _uiState.update { it.copy(creatingLink = true) }
        viewModelScope.launch {
            val result = sharing.createInviteLink(chatId)
            _uiState.update { state ->
                state.copy(
                    creatingLink = false,
                    inviteLink = (result as? AppResult.Success)?.value ?: state.inviteLink
                )
            }

            if (result is AppResult.Failure) _messages.tryEmit(result.error.toUiText())
        }
    }

    fun setAccess(member: DriveMember, access: DriveAccess) {
        if (member.access == access) return

        change(member, { sharing.setAccess(chatId, member.userId, access) }) { members ->
            members.map { if (it.userId == member.userId) it.copy(access = access) else it }
        }
    }

    fun remove(member: DriveMember) =
        change(member, { sharing.remove(chatId, member.userId) }) { members ->
            members.filterNot { it.userId == member.userId }
        }

    fun notify(message: UiText) {
        _messages.tryEmit(message)
    }

    private fun change(
        member: DriveMember,
        action: suspend () -> AppResult<Unit>,
        applied: (List<DriveMember>) -> List<DriveMember>
    ) {
        if (member.userId in _uiState.value.changing) return

        _uiState.update { it.copy(changing = it.changing + member.userId) }
        viewModelScope.launch {
            val result = action()
            _uiState.update { state ->
                state.copy(
                    changing = state.changing - member.userId,
                    members = if (result is AppResult.Success) applied(state.members) else state.members
                )
            }

            if (result is AppResult.Failure) _messages.tryEmit(result.error.toUiText())
        }
    }

    private suspend fun load() {
        val result = sharing.members(chatId)
        val failure = (result as? AppResult.Failure)?.error?.toUiText()
        val firstLoad = _uiState.value.loading

        _uiState.update { state ->
            state.copy(
                loading = false,
                refreshing = false,
                members = (result as? AppResult.Success)?.value ?: state.members,
                error = failure.takeIf { firstLoad }
            )
        }

        if (failure != null && !firstLoad) _messages.tryEmit(failure)
    }

    private fun InviteOutcome.message() = when (this) {
        InviteOutcome.ADDED -> Res.string.sharing_added
        InviteOutcome.NOT_FOUND -> Res.string.sharing_not_found
        InviteOutcome.NOT_ALLOWED -> Res.string.sharing_not_allowed
        InviteOutcome.ALREADY_ADDED -> Res.string.sharing_already_added
    }
}
