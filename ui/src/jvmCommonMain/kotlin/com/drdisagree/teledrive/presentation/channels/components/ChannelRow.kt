package com.drdisagree.teledrive.presentation.channels.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.ChannelAvatar
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_backup_paused
import com.drdisagree.teledrive.resources.channels_channel_container
import com.drdisagree.teledrive.resources.channels_drive_actions
import com.drdisagree.teledrive.resources.channels_encrypted_files
import com.drdisagree.teledrive.resources.channels_open_drive
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import com.drdisagree.teledrive.presentation.channels.driveAccessLabel

@Composable
internal fun ChannelRow(
    channel: DriveChannel,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onChangePicture: () -> Unit,
    onDelete: () -> Unit,
    onBackupPaused: (Boolean) -> Unit,
    canDelete: Boolean,
    actionsFocusable: Boolean,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    val container by animateColorAsState(
        targetValue = if (channel.isActive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(CONTAINER_FADE_MS),
        label = stringResource(Res.string.channels_channel_container)
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(container)
            .clickable(enabled = !channel.isActive, role = Role.Button, onClick = onOpen)
            .focusable(enabled = channel.isActive)
            .semantics { selected = channel.isActive }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        ChannelAvatar(channel = channel)

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        ) {
            Text(
                text = channel.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = channelSubtitle(
                    channel,
                    access = driveAccessLabel(channel.access),
                    encrypted = channel.lockedFiles.takeIf { it > 0 && channel.fileCount == 0 }
                        ?.let { pluralStringResource(Res.plurals.channels_encrypted_files, it, it) }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (channel.backupPaused) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PauseCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(Res.string.channels_backup_paused),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = channel.isActive,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(Res.string.channels_open_drive),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(end = 4.dp)
            )
        }

        Box {
            IconTooltip(label = stringResource(Res.string.channels_drive_actions)) {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.focusProperties { canFocus = actionsFocusable }
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = stringResource(Res.string.channels_drive_actions)
                    )
                }
            }

            ChannelMenu(
                expanded = showMenu,
                channel = channel,
                canDelete = canDelete,
                onDismiss = { showMenu = false },
                onShare = onShare,
                onRename = onRename,
                onChangePicture = onChangePicture,
                onBackupPaused = onBackupPaused,
                onDelete = onDelete
            )
        }
    }
}

private fun channelSubtitle(
    channel: DriveChannel,
    access: String?,
    encrypted: String?
): String = buildString {
    access?.let { append(it).append(" · ") }

    val count = if (channel.isIndexed) channel.fileCount else channel.remoteFileCount

    if (encrypted != null) {
        append(encrypted)
    } else {
        append(if (count == 1) "1 file" else "$count files")
        if (channel.isIndexed) {
            append(" · ")
            append(Formatters.bytes(channel.storedBytes))
        } else {
            append(" · opens on first use")
        }
    }

    val activeFolders = channel.activeBackupFolders.size
    if (activeFolders > 0) {
        append(" · ")
        append(
            if (activeFolders == 1) {
                "1 backup folder"
            } else {
                "$activeFolders backup folders"
            }
        )
    }
}

private const val CONTAINER_FADE_MS = 220
