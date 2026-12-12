package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_backup_failed
import com.drdisagree.teledrive.resources.common_backup_not_backed_up
import com.drdisagree.teledrive.resources.common_backup_queued
import com.drdisagree.teledrive.resources.common_backup_uploading
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder

/** Green used for the "already in the channel" marker on files and folders. */
internal val UploadedGreen = Color(0xFF2E9E5B)

/** Yellow used for files on the ignore list: kept in the folder, never uploaded. */
internal val IgnoredYellow = Color(0xFFF2B705)

private const val BADGE_FADE_MS = 220

/**
 * A row whose message already exists in the channel is backed up even if its state column lags
 * behind (for example a stale QUEUED left over from an interrupted session). Uploads in flight
 * keep their own marker.
 */
internal val DriveFile.effectiveBackupState: BackupState
    get() = when {
        backupState == BackupState.UPLOADING -> BackupState.UPLOADING
        messageId != null -> BackupState.BACKED_UP
        else -> backupState
    }

/**
 * A small corner marker for the backup state: green when the copy lives in the channel, red when
 * it does not, yellow when the file is on the ignore list. Tapping the red marker uploads just
 * that one file; the yellow one does nothing.
 */
@Composable
fun BackupStateBadge(
    file: DriveFile,
    modifier: Modifier = Modifier,
    onUploadClick: (() -> Unit)? = null,
    ignored: Boolean = false
) {
    val state = file.effectiveBackupState
    val canUpload = !ignored && (state == BackupState.NONE || state == BackupState.FAILED)
    val clickable = if (canUpload && onUploadClick != null) {
        Modifier.clickable(onClickLabel = "Upload this item") {
            onUploadClick()
        }
    } else {
        Modifier
    }

    val (icon, tint, label) = when {
        ignored -> Triple(Icons.Filled.CloudOff, IgnoredYellow, "Ignored")
        else -> when (state) {
        BackupState.BACKED_UP -> Triple(
            Icons.Filled.CloudDone,
            UploadedGreen,
            "Uploaded"
        )

        BackupState.UPLOADING -> Triple(
            Icons.Filled.CloudUpload,
            MaterialTheme.colorScheme.tertiary,
            stringResource(Res.string.common_backup_uploading)
        )

        BackupState.QUEUED -> Triple(
            Icons.Filled.CloudQueue,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(Res.string.common_backup_queued)
        )

        BackupState.FAILED -> Triple(
            Icons.Filled.ErrorOutline,
            MaterialTheme.colorScheme.error,
            stringResource(Res.string.common_backup_failed)
        )

        else -> Triple(
            Icons.Filled.CloudOff,
            MaterialTheme.colorScheme.error,
            stringResource(Res.string.common_backup_not_backed_up)
        )
        }
    }
    AnimatedContent(
        targetState = Triple(icon, tint, label),
        transitionSpec = {
            (fadeIn(tween(BADGE_FADE_MS)) + scaleIn(tween(BADGE_FADE_MS), initialScale = 0.6f))
                .togetherWith(fadeOut(tween(BADGE_FADE_MS / 2)))
        },
        contentKey = { it.third },
        modifier = modifier.then(clickable),
        label = "backupBadge"
    ) { (currentIcon, currentTint, currentLabel) ->
        Icon(
            imageVector = currentIcon,
            contentDescription = currentLabel,
            modifier = Modifier.size(18.dp),
            tint = currentTint
        )
    }
}

private enum class FolderBackupMarker { PENDING, UPLOADED, NONE }

/**
 * The folder's corner marker for both the list and the grid: red with the pending count while
 * any file underneath (subfolders included) is missing from the channel, green once everything
 * is uploaded, nothing for a folder with no files at all. Changes cross-fade instead of popping,
 * so a folder that finishes uploading turns green smoothly rather than blinking.
 */
@Composable
fun FolderBackupIndicator(
    folder: DriveFolder,
    modifier: Modifier = Modifier,
    onUploadClick: (() -> Unit)? = null
) {
    val hasFiles = folder.subtreeFileCount > 0 || folder.fileCount > 0
    val marker = when {
        folder.notBackedUpCount > 0 -> FolderBackupMarker.PENDING
        hasFiles -> FolderBackupMarker.UPLOADED
        else -> FolderBackupMarker.NONE
    }
    AnimatedContent(
        targetState = marker,
        transitionSpec = {
            (fadeIn(tween(BADGE_FADE_MS)) + scaleIn(tween(BADGE_FADE_MS), initialScale = 0.6f))
                .togetherWith(
                    fadeOut(tween(BADGE_FADE_MS / 2)) +
                            scaleOut(tween(BADGE_FADE_MS / 2), targetScale = 0.6f)
                )
        },
        modifier = modifier,
        label = "folderBackupBadge"
    ) { current ->
        when (current) {
            FolderBackupMarker.PENDING -> FolderBackupBadge(
                pendingCount = folder.notBackedUpCount,
                onUploadClick = onUploadClick
            )

            FolderBackupMarker.UPLOADED -> Icon(
                imageVector = Icons.Filled.CloudDone,
                contentDescription = "No backup pending",
                modifier = Modifier.size(18.dp),
                tint = UploadedGreen
            )

            FolderBackupMarker.NONE -> Unit
        }
    }
}

/**
 * Corner marker for folders: red with the number of pending files when some are not uploaded,
 * green when every indexed file is already in the channel. Tapping uploads the folder alone.
 */
@Composable
fun FolderBackupBadge(
    pendingCount: Int,
    modifier: Modifier = Modifier,
    onUploadClick: (() -> Unit)? = null
) {
    if (pendingCount <= 0) return
    val clickable = if (onUploadClick != null) {
        Modifier.clickable(onClickLabel = "Upload this item") {
            onUploadClick()
        }
    } else {
        Modifier
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.then(clickable)
    ) {
        Icon(
            imageVector = Icons.Filled.CloudOff,
            contentDescription = stringResource(Res.string.common_backup_not_backed_up),
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.error
        )
        Text(
            text = pendingCount.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.width(16.dp)
        )
    }
}
