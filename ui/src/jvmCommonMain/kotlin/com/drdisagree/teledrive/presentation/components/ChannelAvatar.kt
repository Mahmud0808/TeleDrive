package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveChannel

@Composable
fun ChannelAvatar(
    channel: DriveChannel,
    size: Dp = 48.dp,
    contentDescription: String? = null
) = TelegramAvatar(
    id = channel.chatId,
    name = channel.displayName,
    photoPath = channel.photoPath,
    size = size,
    contentDescription = contentDescription
)
