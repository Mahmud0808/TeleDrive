package com.drdisagree.teledrive.presentation.transfers.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.TransferStage
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.transfer_eta_hours
import com.drdisagree.teledrive.resources.transfer_eta_minutes
import com.drdisagree.teledrive.resources.transfer_eta_seconds
import com.drdisagree.teledrive.resources.transfer_stage_joining
import com.drdisagree.teledrive.resources.transfer_stage_sealing
import com.drdisagree.teledrive.resources.transfer_stage_verifying
import kotlin.time.ComparableTimeMark
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TransferProgressDetails(transfer: TransferTask, resumesAt: ComparableTimeMark?) {
    val waitUntil = resumesAt?.takeIf { transfer.state == TransferState.RUNNING }
    val moving = transfer.state == TransferState.RUNNING && waitUntil == null

    Column {
        LinearWavyProgressIndicator(
            progress = { transfer.progress },
            amplitude = { if (moving) 1f else 0f },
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
                text = if (waitUntil == null) transferRate(transfer) else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        if (waitUntil != null) {
            Spacer(Modifier.height(4.dp))
            RateLimitNotice(resumesAt = waitUntil)
        }
    }
}

@Composable
private fun transferRate(transfer: TransferTask): String {
    val stage = transfer.stage

    return when {
        stage != null -> stringResource(
            when (stage) {
                TransferStage.SEALING -> Res.string.transfer_stage_sealing
                TransferStage.JOINING -> Res.string.transfer_stage_joining
                TransferStage.VERIFYING -> Res.string.transfer_stage_verifying
            }
        )

        transfer.state == TransferState.RUNNING && transfer.speedBytesPerSecond > 0 ->
            speedAndTimeLeft(transfer)

        else -> ""
    }
}

@Composable
private fun speedAndTimeLeft(transfer: TransferTask): String {
    val speed = Formatters.speed(transfer.speedBytesPerSecond)
    val seconds = transfer.etaSeconds ?: return speed
    val eta = when {
        seconds < 60 -> stringResource(Res.string.transfer_eta_seconds, seconds)
        seconds < 3600 -> stringResource(Res.string.transfer_eta_minutes, seconds / 60, seconds % 60)
        else -> stringResource(Res.string.transfer_eta_hours, seconds / 3600, (seconds % 3600) / 60)
    }

    return "$speed · $eta"
}
