package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.transfer.PreviewUploader
import kotlinx.coroutines.CancellationException

suspend fun TelegramClient.downloadIcon(chatId: Long?, iconFileId: String): String? {
    val messageId = PreviewUploader.messageIdOf(iconFileId)
    val resolved = if (chatId != null && messageId != null) {
        try {
            getDocument(chatId, messageId)?.remoteFileId
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        }
    } else {
        null
    }

    for (remoteFileId in listOfNotNull(resolved, iconFileId.substringBefore(":")).distinct()) {
        downloadedPath(remoteFileId)?.let { return it }
    }

    return null
}

private suspend fun TelegramClient.downloadedPath(remoteFileId: String): String? {
    var readyPath: String? = null

    try {
        downloadDocument(remoteFileId).collect { event ->
            if (event is TelegramDownloadEvent.Completed) readyPath = event.localPath
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
    }

    return readyPath
}
