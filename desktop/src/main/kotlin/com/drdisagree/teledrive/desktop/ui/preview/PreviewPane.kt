package com.drdisagree.teledrive.desktop.ui.preview

import com.drdisagree.teledrive.core.common.SafeLog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.desktop.media.player.DesktopMediaPlayer
import com.drdisagree.teledrive.desktop.media.player.VlcPlayback
import com.drdisagree.teledrive.desktop.ui.LocalFullscreenController
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.LinkedText
import com.drdisagree.teledrive.presentation.common.MarkdownText
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.ErrorState
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.LoopingProgressBar
import com.drdisagree.teledrive.presentation.components.iconFor
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.platform.LocalUrlOpener
import com.drdisagree.teledrive.presentation.preview.pdf.PdfViewer
import com.drdisagree.teledrive.presentation.preview.PreviewContent
import com.drdisagree.teledrive.presentation.preview.SpreadsheetPreview
import com.drdisagree.teledrive.presentation.preview.PreviewViewModel
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.preview_image_undecodable
import com.drdisagree.teledrive.resources.preview_no_preview
import com.drdisagree.teledrive.resources.preview_preparing
import com.drdisagree.teledrive.resources.preview_progress_bytes
import com.drdisagree.teledrive.resources.preview_truncated_download_view
import me.saket.telephoto.zoomable.ZoomSpec
import org.jetbrains.compose.animatedimage.animate
import me.saket.telephoto.zoomable.ZoomableContentLocation
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PreviewPane(
    viewModel: PreviewViewModel,
    file: DriveFile,
    snackbarHostState: SnackbarHostState,
    autoplay: Boolean = false,
    showMediaNavigation: Boolean = false,
    hasPreviousMedia: Boolean = false,
    hasNextMedia: Boolean = false,
    onPreviousMedia: () -> Unit = {},
    onNextMedia: () -> Unit = {},
    onPlayerControlsVisibilityChange: (Boolean) -> Unit,
    onImageClick: () -> Unit
) {
    val content by viewModel.contentFor(file).collectAsState()
    val urlOpener = LocalUrlOpener.current
    val preferredAudioLanguage by viewModel.preferredAudioLanguage.collectAsState()
    val preferredSubtitleLanguage by viewModel.preferredSubtitleLanguage.collectAsState()

    val edgeToEdge = when (content) {
        is PreviewContent.Image,
        is PreviewContent.LocalMedia,
        is PreviewContent.StreamedMedia,
        is PreviewContent.Pdf -> true

        else -> false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = if (edgeToEdge) 0.dp else TOP_BAR_INSET)
    ) {
        when (val current = content) {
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

                if (current.total > 0) {
                    LinearWavyProgressIndicator(
                        progress = {
                            (current.transferred.toFloat() / current.total).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LoopingProgressBar(modifier = Modifier.fillMaxWidth())
                }

                Text(
                    text = stringResource(
                        Res.string.preview_progress_bytes,
                        Formatters.bytes(current.transferred),
                        Formatters.bytes(current.total)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            is PreviewContent.Image -> {
                var undecodable by remember(current.model) { mutableStateOf(false) }

                if (undecodable) {
                    EmptyState(
                        icon = Icons.Filled.BrokenImage,
                        title = stringResource(Res.string.preview_image_undecodable)
                    )
                } else {
                    val zoomState = rememberZoomableState(
                        zoomSpec = ZoomSpec(maxZoomFactor = MAX_ZOOM)
                    )
                    var imageSize by remember(current.model) { mutableStateOf(Size.Unspecified) }

                    LaunchedEffect(imageSize) {
                        if (imageSize.isSpecified) {
                            zoomState.setContentLocation(
                                ZoomableContentLocation.scaledInsideAndCenterAligned(imageSize)
                            )
                        }
                    }

                    val imageModifier = Modifier
                        .fillMaxSize()
                        .zoomable(state = zoomState, onClick = { onImageClick() })

                    val animated = rememberAnimatedGif(current.model, file.mimeType)
                    if (animated != null) {
                        LaunchedEffect(animated) {
                            imageSize = Size(
                                animated.codec.width.toFloat(),
                                animated.codec.height.toFloat()
                            )
                        }

                        Image(
                            bitmap = animated.animate(),
                            contentDescription = file.name,
                            modifier = imageModifier,
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        AsyncImage(
                            model = current.model,
                            contentDescription = file.name,
                            modifier = imageModifier,
                            contentScale = ContentScale.Fit,
                            onState = { state ->
                                when (state) {
                                    is AsyncImagePainter.State.Error -> {
                                        SafeLog.w(TAG, "Image decode failed", state.result.throwable)
                                        undecodable = true
                                    }

                                    is AsyncImagePainter.State.Success ->
                                        imageSize = state.painter.intrinsicSize

                                    else -> Unit
                                }
                            }
                        )
                    }
                }
            }

            is PreviewContent.LocalMedia -> if (VlcPlayback.available) {
                DesktopMediaPlayer(
                    mrl = current.path,
                    isAudio = current.isAudio,
                    autoplay = autoplay,
                    showMediaNavigation = showMediaNavigation,
                    hasPrevious = hasPreviousMedia,
                    hasNext = hasNextMedia,
                    onPrevious = onPreviousMedia,
                    onNext = onNextMedia,
                    preferredAudioLanguage = preferredAudioLanguage,
                    preferredSubtitleLanguage = preferredSubtitleLanguage,
                    onPreferredAudioLanguage = viewModel::setPreferredAudioLanguage,
                    onPreferredSubtitleLanguage = viewModel::setPreferredSubtitleLanguage,
                    onControlsVisibilityChange = onPlayerControlsVisibilityChange,
                    resumePosition = { viewModel.resumePosition(file.id) },
                    onSavePosition = { position, duration ->
                        viewModel.savePosition(file.id, position, duration)
                    }
                )
            } else {
                OpenExternallyState(
                    icon = if (current.isAudio) Icons.Filled.Audiotrack else Icons.Filled.Movie,
                    file = file,
                    path = current.path,
                    snackbarHostState = snackbarHostState
                )
            }

            is PreviewContent.Pdf -> FullscreenPdfViewer(
                path = current.path,
                onChromeVisibilityChange = onPlayerControlsVisibilityChange
            ) {
                Box(modifier = Modifier.padding(top = TOP_BAR_INSET)) {
                    OpenExternallyState(
                        icon = Icons.Filled.PictureAsPdf,
                        file = file,
                        path = current.path,
                        snackbarHostState = snackbarHostState
                    )
                }
            }

            is PreviewContent.OpenExternally -> OpenExternallyState(
                icon = iconFor(file.name, file.mimeType),
                file = file,
                path = current.path,
                snackbarHostState = snackbarHostState
            )

            is PreviewContent.Spreadsheet -> SpreadsheetPreview(
                sheets = current.sheets,
                contentPadding = PaddingValues(0.dp)
            )

            is PreviewContent.StreamedMedia -> if (VlcPlayback.available) {
                InlineStreamPlayer(
                    file = file,
                    content = current,
                    autoplay = autoplay,
                    showMediaNavigation = showMediaNavigation,
                    hasPrevious = hasPreviousMedia,
                    hasNext = hasNextMedia,
                    onPrevious = onPreviousMedia,
                    onNext = onNextMedia,
                    preferredAudioLanguage = preferredAudioLanguage,
                    preferredSubtitleLanguage = preferredSubtitleLanguage,
                    onPreferredAudioLanguage = viewModel::setPreferredAudioLanguage,
                    onPreferredSubtitleLanguage = viewModel::setPreferredSubtitleLanguage,
                    onControlsVisibilityChange = onPlayerControlsVisibilityChange,
                    resumePosition = { viewModel.resumePosition(file.id) },
                    onSavePosition = { position, duration ->
                        viewModel.savePosition(file.id, position, duration)
                    }
                )
            } else {
                StreamState(
                    file = file,
                    content = current,
                    onDownload = { viewModel.download(file) },
                    snackbarHostState = snackbarHostState
                )
            }

            is PreviewContent.PlainText -> Box {
                val textScroll = rememberScrollState()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(textScroll)
                        .padding(24.dp)
                ) {
                    if (MimeTypes.isMarkdown(file.mimeType)) {
                        MarkdownText(
                            text = current.text,
                            onOpenUrl = { url -> urlOpener.open(url) }
                        )
                    } else {
                        LinkedText(
                            text = current.text,
                            style = MaterialTheme.typography.bodySmall
                                .copy(fontFamily = FontFamily.Monospace)
                                .copy(color = MaterialTheme.colorScheme.onSurface),
                            linkColor = MaterialTheme.colorScheme.primary,
                            onOpenUrl = { url -> urlOpener.open(url) }
                        )
                    }

                    if (current.truncated) {
                        Text(
                            text = stringResource(Res.string.preview_truncated_download_view),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                VerticalScrollbar(textScroll)
            }

            is PreviewContent.Archive -> Box {
                val archiveListState = rememberLazyListState()

                LazyColumn(
                    state = archiveListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
                ) {
                    items(current.entries) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (entry.isDirectory) {
                                    Icons.Filled.Folder
                                } else {
                                    Icons.AutoMirrored.Filled.InsertDriveFile
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (!entry.isDirectory) {
                                Text(
                                    text = Formatters.bytes(entry.sizeBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                VerticalScrollbar(archiveListState)
            }

            is PreviewContent.RequiresDownload -> DownloadState(
                sizeBytes = current.sizeBytes,
                onDownload = { viewModel.download(file) }
            )

            is PreviewContent.Unsupported -> EmptyState(
                icon = Icons.Outlined.Description,
                title = stringResource(Res.string.preview_no_preview),
                description = stringResource(current.reasonRes),
                actionLabel = if (file.hasLocalCopy) null else stringResource(Res.string.common_download),
                onAction = if (file.hasLocalCopy) null else ({ viewModel.download(file) })
            )

            is PreviewContent.Failed -> ErrorState(message = stringResource(current.messageRes))
        }
    }
}

@Composable
private fun FullscreenPdfViewer(
    path: String,
    onChromeVisibilityChange: (Boolean) -> Unit,
    failure: @Composable () -> Unit
) {
    val controller = LocalFullscreenController.current
    val fullscreen = controller?.isFullscreen() == true

    LaunchedEffect(fullscreen) { onChromeVisibilityChange(!fullscreen) }

    DisposableEffect(controller) {
        onDispose {
            if (controller != null && controller.isFullscreen()) controller.toggle()
        }
    }

    PdfViewer(
        path = path,
        contentPadding = PaddingValues(top = if (fullscreen) 0.dp else TOP_BAR_INSET),
        fullscreen = if (controller != null) fullscreen else null,
        onToggleFullscreen = { controller?.toggle() },
        failure = failure
    )
}

private val TOP_BAR_INSET = 72.dp

private const val TAG = "DesktopPreview"
private const val MAX_ZOOM = 6f
