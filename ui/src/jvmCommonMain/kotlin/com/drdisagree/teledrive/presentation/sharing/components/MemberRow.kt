package com.drdisagree.teledrive.presentation.sharing.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.presentation.channels.driveAccessLabel
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.TelegramAvatar
import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_can_edit
import com.drdisagree.teledrive.resources.channels_view_only
import com.drdisagree.teledrive.resources.sharing_remove_access
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MemberRow(
    member: DriveMember,
    changing: Boolean,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
    ) {
        TelegramAvatar(
            id = member.userId,
            name = member.name,
            photoPath = member.photoPath,
            size = 40.dp
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = member.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            member.username?.let { username ->
                Text(
                    text = "@$username",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AccessMenu(
            access = member.access,
            enabled = !changing,
            onView = onView,
            onEdit = onEdit,
            onRemove = onRemove
        )
    }
}

@Composable
private fun AccessMenu(
    access: DriveAccess,
    enabled: Boolean,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val closing: (() -> Unit) -> () -> Unit = { action ->
        {
            expanded = false
            action()
        }
    }

    Box {
        TextButton(onClick = { expanded = true }, enabled = enabled) {
            Text(driveAccessLabel(access).orEmpty())
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }

        GlassDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FocusRingHost {
                AccessItem(
                    label = stringResource(Res.string.channels_view_only),
                    icon = Icons.Filled.Visibility,
                    selected = access == DriveAccess.VIEW,
                    onClick = closing(onView)
                )

                AccessItem(
                    label = stringResource(Res.string.channels_can_edit),
                    icon = Icons.Filled.Edit,
                    selected = access == DriveAccess.EDIT,
                    onClick = closing { if (access != DriveAccess.EDIT) onEdit() }
                )

                AccessItem(
                    label = stringResource(Res.string.sharing_remove_access),
                    icon = Icons.Filled.PersonRemove,
                    selected = false,
                    onClick = closing(onRemove)
                )
            }
        }
    }
}

@Composable
private fun AccessItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = if (selected) ({ Icon(Icons.Filled.Check, contentDescription = null) }) else null,
        onClick = onClick
    )
}
