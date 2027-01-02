package com.drdisagree.teledrive.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.drdisagree.teledrive.core.telegram.TelegramConnectionState
import com.drdisagree.teledrive.presentation.components.ConnectionIndicator
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.home_status_connected
import com.drdisagree.teledrive.resources.home_status_connecting
import com.drdisagree.teledrive.resources.home_status_failed
import com.drdisagree.teledrive.resources.home_status_offline
import com.drdisagree.teledrive.resources.home_status_syncing
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** Only shown when connectivity needs attention; a recovery shows briefly, then the row goes. */
@Composable
internal fun rememberConnectionStatus(
    offline: Boolean,
    connection: TelegramConnectionState,
    known: Boolean,
    claimFirstConnect: () -> Boolean
): ConnectionStatus? {
    val problem = when {
        !known -> null

        connection == TelegramConnectionState.FAILED -> ConnectionStatus(
            ConnectionIndicator.OFFLINE,
            Res.string.home_status_failed
        )

        offline -> ConnectionStatus(
            ConnectionIndicator.OFFLINE,
            Res.string.home_status_offline
        )

        connection == TelegramConnectionState.READY -> null

        connection == TelegramConnectionState.UPDATING -> ConnectionStatus(
            ConnectionIndicator.WORKING,
            Res.string.home_status_syncing
        )

        else -> ConnectionStatus(
            ConnectionIndicator.WORKING,
            Res.string.home_status_connecting
        )
    }

    var shown by remember { mutableStateOf<ConnectionStatus?>(null) }
    var showRecovered by remember { mutableStateOf(false) }

    LaunchedEffect(problem, known) {
        if (problem != null) {
            showRecovered = false
            shown = problem
        } else if (shown != null || (known && claimFirstConnect())) {
            shown = null
            showRecovered = true
            delay(RECOVERED_VISIBLE_MS.milliseconds)
            showRecovered = false
        }
    }

    return shown ?: if (showRecovered) {
        ConnectionStatus(ConnectionIndicator.CONNECTED, Res.string.home_status_connected)
    } else {
        null
    }
}

private const val RECOVERED_VISIBLE_MS = 2_000L
