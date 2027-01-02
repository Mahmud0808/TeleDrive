package com.drdisagree.teledrive.presentation.preview.page

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.TelegramDataSourceFactory
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.LinkMetadata
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.LinkedText
import com.drdisagree.teledrive.presentation.common.MarkdownText
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.common.normalizeUrl
import com.drdisagree.teledrive.presentation.common.openWith
import com.drdisagree.teledrive.presentation.common.scaledBy
import com.drdisagree.teledrive.presentation.common.soleUrlOf
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.ErrorState
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.LoopingProgressBar
import com.drdisagree.teledrive.presentation.components.iconFor
import com.drdisagree.teledrive.presentation.preview.MediaPlayer
import com.drdisagree.teledrive.presentation.preview.PlayerSession
import com.drdisagree.teledrive.presentation.preview.PreviewContent
import com.drdisagree.teledrive.presentation.preview.PreviewTopBarHeight
import com.drdisagree.teledrive.presentation.preview.SavedLink
import com.drdisagree.teledrive.presentation.preview.SpreadsheetPreview
import com.drdisagree.teledrive.presentation.preview.ZoomableImage
import com.drdisagree.teledrive.presentation.preview.archive.ArchiveList
import com.drdisagree.teledrive.presentation.preview.pdf.PdfViewer
import com.drdisagree.teledrive.presentation.preview.previewContentPadding
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.preview_download_view
import com.drdisagree.teledrive.resources.preview_no_preview
import com.drdisagree.teledrive.resources.preview_open_with
import com.drdisagree.teledrive.resources.preview_pdf_open_failed
import com.drdisagree.teledrive.resources.preview_preparing
import com.drdisagree.teledrive.resources.preview_progress_bytes
import com.drdisagree.teledrive.resources.preview_requires_download
import com.drdisagree.teledrive.resources.preview_truncated_download_view
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PreviewPage(
    file: DriveFile,
    content: PreviewContent,
    isActivePage: Boolean,
    dataSourceFactory: TelegramDataSourceFactory,
    onDownload: () -> Unit,
    chromeVisible: Boolean,
    chromeHeld: Boolean,
    allowBackgroundPlayback: Boolean,
    autoplay: Boolean = false,
    startRequested: Boolean = false,
    onStartHandled: () -> Unit = {},
    showMediaNavigation: Boolean = false,
    hasPreviousMedia: Boolean = false,
    hasNextMedia: Boolean = false,
    onPreviousMedia: () -> Unit = {},
    onNextMedia: () -> Unit = {},
    onAutoNextMedia: () -> Unit = {},
    onAutoAdvanceSettled: () -> Unit = {},
    preferredAudioLanguage: String,
    preferredSubtitleLanguage: String,
    onPreferredAudioLanguage: (String) -> Unit,
    onPreferredSubtitleLanguage: (String) -> Unit,
    onToggleChrome: () -> Unit,
    onChromeRequested: (Boolean) -> Unit,
    resumePosition: suspend () -> Long,
    onSavePosition: (Long, Long) -> Unit,
    loadLinkMetadata: suspend (String) -> LinkMetadata?,
    playerSession: PlayerSession,
    storedTextScale: Float,
    onTextScaleChange: (Float) -> Unit
) {
    // One state for the screen's life: re-creating it on save would leave the gesture writing to a
    // state nothing renders.
    var textScale by remember { mutableFloatStateOf(storedTextScale) }
    LaunchedEffect(storedTextScale) {
        if (storedTextScale != textScale) textScale = storedTextScale
    }

    val pinchToScale = Modifier.pointerInput(file.id) {
        awaitEachGesture {
            do {
                val event = awaitPointerEvent()
                if (event.changes.count { it.pressed } >= 2) {
                    val zoom = event.calculateZoom()
                    if (zoom != 1f) {
                        textScale = (textScale * zoom).coerceIn(TEXT_SCALE_MIN, TEXT_SCALE_MAX)
                        event.changes.forEach { it.consume() }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }

    // Written once the pinch settles, not on every frame of the gesture.
    LaunchedEffect(textScale) {
        if (textScale != storedTextScale) {
            delay(TEXT_SCALE_SAVE_DELAY_MS.milliseconds)
            onTextScaleChange(textScale)
        }
    }

    when (content) {
        is PreviewContent.Loading -> LoadingState()

        is PreviewContent.DownloadProgress -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(Res.string.preview_preparing, file.name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 20.dp)
            )

            if (content.total > 0) {
                LinearWavyProgressIndicator(
                    progress = {
                        (content.transferred.toFloat() / content.total).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LoopingProgressBar(modifier = Modifier.fillMaxWidth())
            }

            Text(
                text = stringResource(
                    Res.string.preview_progress_bytes,
                    Formatters.bytes(content.transferred),
                    Formatters.bytes(content.total)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        is PreviewContent.Image -> ZoomableImage(
            model = content.model,
            contentDescription = file.name,
            onTap = onToggleChrome
        )

        is PreviewContent.LocalMedia,
        is PreviewContent.StreamedMedia ->
            MediaPlayer(
                content = content,
                title = file.name,
                fileId = file.id,
                dataSourceFactory = dataSourceFactory,
                isActivePage = isActivePage,
                controlsVisible = chromeVisible,
                controlsHeld = chromeHeld,
                allowBackgroundPlayback = allowBackgroundPlayback,
                autoplay = autoplay,
                startRequested = startRequested,
                onStartHandled = onStartHandled,
                showMediaNavigation = showMediaNavigation,
                hasPrevious = hasPreviousMedia,
                hasNext = hasNextMedia,
                onPrevious = onPreviousMedia,
                onNext = onNextMedia,
                onAutoNext = onAutoNextMedia,
                onAutoAdvanceSettled = onAutoAdvanceSettled,
                preferredAudioLanguage = preferredAudioLanguage,
                preferredSubtitleLanguage = preferredSubtitleLanguage,
                onPreferredAudioLanguage = onPreferredAudioLanguage,
                onPreferredSubtitleLanguage = onPreferredSubtitleLanguage,
                onControlsVisibilityChanged = onChromeRequested,
                resumePosition = resumePosition,
                onSavePosition = onSavePosition,
                session = playerSession
            )

        is PreviewContent.Pdf -> PdfViewer(
            path = content.path,
            contentPadding = WindowInsets.systemBars
                .asPaddingValues()
                .add(top = animateDpAsState(if (chromeVisible) PreviewTopBarHeight else 0.dp).value),
            controlsVisible = chromeVisible,
            onTap = onToggleChrome,
            failure = { ErrorState(message = stringResource(Res.string.preview_pdf_open_failed)) }
        )

        is PreviewContent.PlainText -> if (soleUrlOf(content.text) != null) {
            val url = normalizeUrl(soleUrlOf(content.text).orEmpty())
            val linkContext = LocalContext.current

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .then(pinchToScale)
                    .padding(previewContentPadding())
            ) {
                SavedLink(
                    textScale = textScale,
                    url = url,
                    onOpen = { openUrl(linkContext, url) },
                    loadMetadata = loadLinkMetadata
                )
            }
        } else Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(pinchToScale)
                .padding(previewContentPadding())
        ) {
            val linkContext = LocalContext.current

            if (MimeTypes.isMarkdown(file.mimeType)) {
                MarkdownText(
                    text = content.text,
                    textScale = textScale,
                    onOpenUrl = { url -> openUrl(linkContext, url) }
                )
            } else {
                LinkedText(
                    text = content.text,
                    style = MaterialTheme.typography.bodySmall
                        .copy(fontFamily = FontFamily.Monospace)
                        .copy(color = MaterialTheme.colorScheme.onSurface)
                        .scaledBy(textScale),
                    linkColor = MaterialTheme.colorScheme.primary,
                    onOpenUrl = { url -> openUrl(linkContext, url) }
                )
            }

            if (content.truncated) {
                Text(
                    text = stringResource(Res.string.preview_truncated_download_view),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        is PreviewContent.Archive -> ArchiveList(content)

        is PreviewContent.Spreadsheet -> SpreadsheetPreview(
            sheets = content.sheets,
            contentPadding = previewContentPadding()
        )

        is PreviewContent.RequiresDownload -> EmptyState(
            icon = Icons.Filled.Download,
            title = stringResource(Res.string.preview_download_view),
            description = stringResource(
                Res.string.preview_requires_download,
                Formatters.bytes(content.sizeBytes)
            ),
            actionLabel = stringResource(Res.string.common_download),
            onAction = onDownload
        )

        is PreviewContent.OpenExternally -> {
            val openContext = LocalContext.current
            val chooserTitle = stringResource(Res.string.preview_open_with)

            EmptyState(
                icon = iconFor(file.name, file.mimeType),
                title = stringResource(Res.string.preview_no_preview),
                description = Formatters.bytes(file.sizeBytes),
                actionLabel = chooserTitle,
                onAction = { openWith(openContext, content.path, file.mimeType, chooserTitle) }
            )
        }

        is PreviewContent.Unsupported -> EmptyState(
            icon = Icons.Outlined.Description,
            title = stringResource(Res.string.preview_no_preview),
            description = stringResource(content.reasonRes),
            actionLabel = if (file.hasLocalCopy) null else stringResource(Res.string.common_download),
            onAction = if (file.hasLocalCopy) null else onDownload
        )

        is PreviewContent.Failed -> ErrorState(message = stringResource(content.messageRes))
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    }
}

private const val TEXT_SCALE_MIN = 0.7f
private const val TEXT_SCALE_MAX = 3f
private const val TEXT_SCALE_SAVE_DELAY_MS = 400L
