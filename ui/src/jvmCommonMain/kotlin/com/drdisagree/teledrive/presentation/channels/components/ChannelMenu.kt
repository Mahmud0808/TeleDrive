package com.drdisagree.teledrive.presentation.channels.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_change_picture
import com.drdisagree.teledrive.resources.channels_delete_telegram
import com.drdisagree.teledrive.resources.channels_leave_drive
import com.drdisagree.teledrive.resources.channels_pause_backup
import com.drdisagree.teledrive.resources.channels_resume_backup
import com.drdisagree.teledrive.resources.channels_share_drive
import com.drdisagree.teledrive.resources.common_rename
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ChannelMenu(
    expanded: Boolean,
    channel: DriveChannel,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onChangePicture: () -> Unit,
    onBackupPaused: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val closing: (() -> Unit) -> () -> Unit = { action ->
        {
            onDismiss()
            action()
        }
    }

    GlassDropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        FocusRingHost {
            if (channel.owned) {
                ChannelMenuItem(Res.string.channels_share_drive, Icons.Filled.PersonAdd, closing(onShare))

                ChannelMenuItem(
                    Res.string.common_rename,
                    Icons.Filled.DriveFileRenameOutline,
                    closing(onRename)
                )

                ChannelMenuItem(
                    Res.string.channels_change_picture,
                    Icons.Filled.AddAPhoto,
                    closing(onChangePicture)
                )
            }

            if (channel.canEdit && (channel.backupPaused || channel.activeBackupFolders.isNotEmpty())) {
                ChannelMenuItem(
                    if (channel.backupPaused) Res.string.channels_resume_backup else Res.string.channels_pause_backup,
                    if (channel.backupPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    closing { onBackupPaused(!channel.backupPaused) }
                )
            }

            ChannelMenuItem(
                if (channel.owned) Res.string.channels_delete_telegram else Res.string.channels_leave_drive,
                if (channel.owned) Icons.Filled.Delete else Icons.AutoMirrored.Filled.Logout,
                closing(onDelete),
                enabled = canDelete
            )
        }
    }
}

@Composable
private fun ChannelMenuItem(
    label: StringResource,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        enabled = enabled,
        onClick = onClick
    )
}
