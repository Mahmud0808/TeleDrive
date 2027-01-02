package com.drdisagree.teledrive.desktop.ui.preview

import com.drdisagree.teledrive.core.crypto.DriveKeys
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.media.PartedMediaByteSource
import com.drdisagree.teledrive.core.media.StreamedFiles
import com.drdisagree.teledrive.core.media.TelegramMediaByteSource
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.desktop.media.MediaStreamServer
import com.drdisagree.teledrive.desktop.media.player.DesktopMediaPlayer
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.preview.PreviewContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun InlineStreamPlayer(
    file: DriveFile,
    content: PreviewContent.StreamedMedia,
    autoplay: Boolean = false,
    showMediaNavigation: Boolean = false,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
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
    val streamedFiles = koinInject<StreamedFiles>()
    val streamCrypto = koinInject<StreamCrypto>()
    val driveKeys = koinInject<DriveKeys>()

    val url by produceState<String?>(null, file.id) {
        val served = withContext(Dispatchers.IO) {
            val contentKey = if (content.encrypted) driveKeys.get(file.chatId) else null

            streamServer.serve(file.name, file.mimeType) {
                if (content.parts.isEmpty()) {
                    TelegramMediaByteSource(streamedFiles, content.remoteFileId)
                } else {
                    PartedMediaByteSource(
                        telegramClient = telegramClient,
                        streamCrypto = streamCrypto,
                        parts = content.parts,
                        encrypted = content.encrypted,
                        contentKey = contentKey,
                        streamedFiles = streamedFiles
                    )
                }
            }
        }

        value = served
        awaitDispose { streamServer.release(served) }
    }

    val mrl = url ?: run {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularWavyProgressIndicator()
        }
        return
    }

    DesktopMediaPlayer(
        mrl = mrl,
        isAudio = content.isAudio,
        autoplay = autoplay,
        showMediaNavigation = showMediaNavigation,
        hasPrevious = hasPrevious,
        hasNext = hasNext,
        onPrevious = onPrevious,
        onNext = onNext,
        preferredAudioLanguage = preferredAudioLanguage,
        preferredSubtitleLanguage = preferredSubtitleLanguage,
        onPreferredAudioLanguage = onPreferredAudioLanguage,
        onPreferredSubtitleLanguage = onPreferredSubtitleLanguage,
        onControlsVisibilityChange = onControlsVisibilityChange,
        resumePosition = resumePosition,
        onSavePosition = onSavePosition
    )
}
