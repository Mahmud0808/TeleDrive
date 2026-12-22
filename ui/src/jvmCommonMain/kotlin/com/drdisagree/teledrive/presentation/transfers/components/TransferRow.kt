package com.drdisagree.teledrive.presentation.transfers.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.TransferStage
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.transfers.TransferThumbnail
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_dismiss
import com.drdisagree.teledrive.resources.transfer_eta_hours
import com.drdisagree.teledrive.resources.transfer_eta_minutes
import com.drdisagree.teledrive.resources.transfer_eta_seconds
import com.drdisagree.teledrive.resources.transfer_stage_joining
import com.drdisagree.teledrive.resources.transfer_stage_sealing
import com.drdisagree.teledrive.resources.transfer_stage_verifying
import com.drdisagree.teledrive.resources.transfer_type_backup
import com.drdisagree.teledrive.resources.transfer_type_download
import com.drdisagree.teledrive.resources.transfer_type_restore
import com.drdisagree.teledrive.resources.transfer_type_upload
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TransferRow(
    transfer: TransferTask,
    primaryIcon: ImageVector? = null,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    actionsFocusable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val actions = Modifier.focusProperties { canFocus = actionsFocusable }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clip(MaterialTheme.shapes.large)
            .indication(interactionSource, ripple())
            .focusable(interactionSource = interactionSource)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TransferThumbnail(transfer = transfer)
                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transfer.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = buildString {
                            append(
                                when (transfer.type) {
                                    TransferType.UPLOAD -> stringResource(Res.string.transfer_type_upload)
                                    TransferType.DOWNLOAD -> stringResource(Res.string.transfer_type_download)
                                    TransferType.BACKUP -> stringResource(Res.string.transfer_type_backup)
                                    TransferType.RESTORE -> stringResource(Res.string.transfer_type_restore)
                                }
                            )
                            append(" · ")
                            append(Formatters.bytes(transfer.sizeBytes))

                            transfer.errorMessage?.let {
                                append(" · ")
                                append(it)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (transfer.state == TransferState.FAILED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (primaryIcon != null && onPrimary != null) {
                    IconTooltip(label = primaryLabel.orEmpty()) {
                        IconButton(onClick = onPrimary, modifier = actions) {
                            Icon(primaryIcon, contentDescription = primaryLabel)
                        }
                    }
                }

                if (onCancel != null) {
                    val cancelLabel = if (transfer.state.isTerminal) {
                        stringResource(Res.string.common_dismiss)
                    } else {
                        stringResource(Res.string.common_cancel)
                    }

                    IconTooltip(label = cancelLabel) {
                        IconButton(onClick = onCancel, modifier = actions) {
                            Icon(
                                imageVector = Icons.Filled.Cancel,
                                contentDescription = cancelLabel
                            )
                        }
                    }
                }
            }

            if (transfer.state == TransferState.RUNNING ||
                transfer.state == TransferState.PAUSED
            ) {
                Spacer(Modifier.height(10.dp))
                LinearWavyProgressIndicator(
                    progress = { transfer.progress },
                    amplitude = { if (transfer.state == TransferState.RUNNING) 1f else 0f },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Formatters.percent(transfer.progress),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = transferRate(transfer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun transferRate(transfer: TransferTask): String {
    val stage = transfer.stage

    if (stage != null) {
        return stringResource(
            when (stage) {
                TransferStage.SEALING -> Res.string.transfer_stage_sealing
                TransferStage.JOINING -> Res.string.transfer_stage_joining
                TransferStage.VERIFYING -> Res.string.transfer_stage_verifying
            }
        )
    }

    if (transfer.state != TransferState.RUNNING || transfer.speedBytesPerSecond <= 0) return ""

    val speed = Formatters.speed(transfer.speedBytesPerSecond)
    val seconds = transfer.etaSeconds ?: return speed
    val eta = when {
        seconds < 60 -> stringResource(Res.string.transfer_eta_seconds, seconds)
        seconds < 3600 -> stringResource(Res.string.transfer_eta_minutes, seconds / 60, seconds % 60)
        else -> stringResource(Res.string.transfer_eta_hours, seconds / 3600, (seconds % 3600) / 60)
    }

    return "$speed · $eta"
}
