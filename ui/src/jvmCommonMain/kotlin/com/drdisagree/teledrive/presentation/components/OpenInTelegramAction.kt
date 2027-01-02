package com.drdisagree.teledrive.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.presentation.common.TelegramMessageLink
import com.drdisagree.teledrive.presentation.platform.LocalTelegramLinkOpener
import com.drdisagree.teledrive.presentation.platform.TelegramLinkOpener
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_open_in_telegram
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun openInTelegramAction(link: TelegramMessageLink?, onOpened: () -> Unit = {}): MenuAction? {
    if (link == null) return null

    val opener = LocalTelegramLinkOpener.current

    return MenuAction(
        label = stringResource(Res.string.files_open_in_telegram),
        icon = Icons.AutoMirrored.Filled.Send
    ) {
        opener.openMessage(link)
        onOpened()
    }
}

internal fun TelegramLinkOpener.openMessage(link: TelegramMessageLink): Boolean =
    (canOpenTelegram && open(link.appUrl)) || open(link.webUrl)
