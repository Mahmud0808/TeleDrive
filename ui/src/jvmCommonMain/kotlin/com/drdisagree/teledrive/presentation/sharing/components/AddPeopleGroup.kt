package com.drdisagree.teledrive.presentation.sharing.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.presentation.settings.SettingsClickRow
import com.drdisagree.teledrive.presentation.settings.SettingsGroup
import com.drdisagree.teledrive.presentation.sharing.DriveSharingUiState
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.sharing_copy_link
import com.drdisagree.teledrive.resources.sharing_invite_link
import com.drdisagree.teledrive.resources.sharing_invite_link_note
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AddPeopleGroup(
    state: DriveSharingUiState,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onCreateLink: () -> Unit,
    onCopyLink: (String) -> Unit
) {
    val link = state.inviteLink

    SettingsGroup {
        add {
            AddPersonField(
                query = state.query,
                adding = state.adding,
                canAdd = state.canAdd,
                onQueryChange = onQueryChange,
                onAdd = onAdd
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.Link,
                title = stringResource(Res.string.sharing_invite_link),
                subtitle = stringResource(Res.string.sharing_invite_link_note),
                enabled = !state.creatingLink,
                onClick = onCreateLink
            )
        }

        add(visible = link != null) {
            SettingsClickRow(
                icon = Icons.Filled.ContentCopy,
                title = stringResource(Res.string.sharing_copy_link),
                subtitle = link.orEmpty(),
                onClick = { link?.let(onCopyLink) }
            )
        }
    }
}
