package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.TransferProgress
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_retry
import com.drdisagree.teledrive.resources.home_transfers_done
import com.drdisagree.teledrive.resources.home_transfers_failed
import com.drdisagree.teledrive.resources.home_transfers_failed_hint
import com.drdisagree.teledrive.resources.home_transfers_in_progress
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TransfersCard(
    progress: TransferProgress,
    failedCount: Int,
    onOpenTransfers: () -> Unit,
    onRetryFailed: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        if (progress.count > 0) {
            val fraction by animateFloatAsState(progress.fraction)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenTransfers)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                TransfersRow(
                    icon = Icons.Filled.SwapVert,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    iconBackground = MaterialTheme.colorScheme.primaryContainer,
                    title = pluralStringResource(
                        Res.plurals.home_transfers_in_progress,
                        progress.count,
                        progress.count
                    ),
                    subtitle = stringResource(
                        Res.string.home_transfers_done,
                        Formatters.percent(progress.fraction),
                        Formatters.bytes(progress.doneBytes),
                        Formatters.bytes(progress.totalBytes)
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(14.dp))
                LinearWavyProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (progress.count > 0 && failedCount > 0) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
        if (failedCount > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenTransfers)
                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
            ) {
                TransfersRow(
                    icon = Icons.Filled.ErrorOutline,
                    iconTint = MaterialTheme.colorScheme.onErrorContainer,
                    iconBackground = MaterialTheme.colorScheme.errorContainer,
                    title = pluralStringResource(
                        Res.plurals.home_transfers_failed,
                        failedCount,
                        failedCount
                    ),
                    subtitle = stringResource(Res.string.home_transfers_failed_hint)
                ) {
                    FilledTonalButton(onClick = onRetryFailed) {
                        Text(stringResource(Res.string.common_retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun TransfersRow(
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(ICON_CONTAINER)
                .background(iconBackground, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint)
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

private val ICON_CONTAINER = 40.dp
