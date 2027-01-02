package com.drdisagree.teledrive.presentation.sharing.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.presentation.sharing.DriveSharingUiState
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.sharing_note
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SharingContent(
    state: DriveSharingUiState,
    padding: PaddingValues,
    scrollState: ScrollState,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onCreateLink: () -> Unit,
    onCopyLink: (String) -> Unit,
    onView: (DriveMember) -> Unit,
    onEdit: (DriveMember) -> Unit,
    onRemove: (DriveMember) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Spacer(Modifier.height(padding.calculateTopPadding() + 8.dp))

        AddPeopleGroup(
            state = state,
            onQueryChange = onQueryChange,
            onAdd = onAdd,
            onCreateLink = onCreateLink,
            onCopyLink = onCopyLink
        )

        PeopleList(
            members = state.members,
            changing = state.changing,
            onView = onView,
            onEdit = onEdit,
            onRemove = onRemove
        )

        Text(
            text = stringResource(Res.string.sharing_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        Spacer(Modifier.height(24.dp + padding.calculateBottomPadding()))
    }
}
