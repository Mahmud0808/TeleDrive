package com.drdisagree.teledrive.presentation.transfers.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.error_rate_limited
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun transferErrorText(message: String): String {
    val waitSeconds = remember(message) {
        TelegramException.from(UNKNOWN_CODE, message).retryAfterSeconds
    }

    return if (waitSeconds == null) {
        message
    } else {
        stringResource(Res.string.error_rate_limited, waitSeconds)
    }
}

private const val UNKNOWN_CODE = 0
