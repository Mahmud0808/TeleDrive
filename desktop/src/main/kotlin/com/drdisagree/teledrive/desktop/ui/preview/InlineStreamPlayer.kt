package com.drdisagree.teledrive.desktop.ui.preview

import com.drdisagree.teledrive.core.crypto.DriveKeys
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.media.PartedMediaByteSource
import com.drdisagree.teledrive.core.media.TelegramMediaByteSource
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.desktop.media.MediaStreamServer
import com.drdisagree.teledrive.desktop.media.player.DesktopMediaPlayer
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.preview.PreviewContent
import org.koin.compose.koinInject

@Composable
internal fun InlineStreamPlayer(
    file: DriveFile,
    content: PreviewContent.StreamedMedia,
    preferredAudioLanguage: String,
    preferredSubtitleLanguage: String,
    onPreferredAudioLanguage: (String) -> Unit,
    onPreferredSubtitleLanguage: (String) -> Unit,
    onControlsVisibilityChange: (Boolean) -> Unit,
    resumePosition: suspend () -> Long,
    onSavePosition: (Long, Long) -> Unit
) {
    val streamServer = koinInject<MediaStreamServer>()
    val telegramClient = koinInject<TelegramClient>()
    val streamCrypto = koinInject<StreamCrypto>()
    val driveKeys = koinInject<DriveKeys>()
    val url = remember(file.id) {
        streamServer.serve(file.name, file.mimeType) {
            if (content.parts.isEmpty()) {
                TelegramMediaByteSource(telegramClient, content.remoteFileId)
            } else {
                PartedMediaByteSource(
                    telegramClient = telegramClient,
                    streamCrypto = streamCrypto,
                    parts = content.parts,
                    encrypted = content.encrypted,
                    contentKey = if (content.encrypted) {
                        driveKeys.get(file.chatId)
                    } else {
                        null
                    }
                )
            }
        }
    }
    DesktopMediaPlayer(
        mrl = url,
        isAudio = content.isAudio,
        preferredAudioLanguage = preferredAudioLanguage,
        preferredSubtitleLanguage = preferredSubtitleLanguage,
        onPreferredAudioLanguage = onPreferredAudioLanguage,
        onPreferredSubtitleLanguage = onPreferredSubtitleLanguage,
        onControlsVisibilityChange = onControlsVisibilityChange,
        resumePosition = resumePosition,
        onSavePosition = onSavePosition
    )
}
