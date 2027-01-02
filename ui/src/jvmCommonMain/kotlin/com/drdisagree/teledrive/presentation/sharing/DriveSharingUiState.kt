package com.drdisagree.teledrive.presentation.sharing

import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.presentation.common.UiText

data class DriveSharingUiState(
    val driveName: String = "",
    val query: String = "",
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val adding: Boolean = false,
    val creatingLink: Boolean = false,
    val inviteLink: String? = null,
    val members: List<DriveMember> = emptyList(),
    val changing: Set<Long> = emptySet(),
    val error: UiText? = null
) {
    val canAdd: Boolean get() = query.isNotBlank() && !adding
}
