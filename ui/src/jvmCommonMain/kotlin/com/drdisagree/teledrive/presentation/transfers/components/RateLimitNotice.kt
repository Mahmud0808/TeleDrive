package com.drdisagree.teledrive.presentation.transfers.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.transfer_rate_limited
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RateLimitNotice(resumesAt: ComparableTimeMark) {
    var secondsLeft by remember(resumesAt) { mutableLongStateOf(secondsUntil(resumesAt)) }

    LaunchedEffect(resumesAt) {
        while (secondsLeft > 0) {
            delay(REFRESH_MS.milliseconds)
            secondsLeft = secondsUntil(resumesAt)
        }
    }

    Text(
        text = stringResource(
            Res.string.transfer_rate_limited,
            Formatters.duration(secondsLeft * MS_PER_SECOND)
        ),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

private fun secondsUntil(mark: ComparableTimeMark): Long =
    (-mark.elapsedNow()).inWholeSeconds.coerceAtLeast(0)

private const val REFRESH_MS = 250L
private const val MS_PER_SECOND = 1_000L
