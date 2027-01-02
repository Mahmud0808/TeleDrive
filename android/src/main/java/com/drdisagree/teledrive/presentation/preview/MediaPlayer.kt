package com.drdisagree.teledrive.presentation.preview

import android.graphics.Color
import android.net.Uri
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecDecoderException
import androidx.media3.exoplayer.mediacodec.MediaCodecRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.media.PipController
import com.drdisagree.teledrive.core.media.TelegramDataSourceFactory
import com.drdisagree.teledrive.core.media.ThumbnailModel
import com.drdisagree.teledrive.presentation.platform.rememberIsTv
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_retry
import com.drdisagree.teledrive.resources.player_codec_unsupported
import com.drdisagree.teledrive.resources.player_playback_failed
import com.drdisagree.teledrive.resources.player_unlock_controls
import android.content.Context
import android.view.LayoutInflater
import androidx.compose.runtime.key
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.drdisagree.teledrive.presentation.preview.player.AudioStage

/**
 * PlayerView renders only the video; controls are Compose so they follow the theme and window
 * insets.
 */
@OptIn(UnstableApi::class)
@Composable
fun MediaPlayer(
    content: PreviewContent,
    title: String,
    fileId: String,
    dataSourceFactory: TelegramDataSourceFactory,
    isActivePage: Boolean,
    controlsVisible: Boolean = true,
    controlsHeld: Boolean = false,
    allowBackgroundPlayback: Boolean = false,
    autoplay: Boolean = false,
    startRequested: Boolean = false,
    onStartHandled: () -> Unit = {},
    showMediaNavigation: Boolean = false,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onAutoNext: () -> Unit = {},
    onAutoAdvanceSettled: () -> Unit = {},
    preferredAudioLanguage: String = "",
    preferredSubtitleLanguage: String = "",
    onPreferredAudioLanguage: (String) -> Unit = {},
    onPreferredSubtitleLanguage: (String) -> Unit = {},
    onControlsVisibilityChanged: (Boolean) -> Unit = {},
    resumePosition: suspend () -> Long = { 0L },
    onSavePosition: (Long, Long) -> Unit = { _, _ -> },
    session: PlayerSession = remember { PlayerSession() },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activePage by rememberUpdatedState(isActivePage)
    val notifyControls by rememberUpdatedState(onControlsVisibilityChanged)
    val audioLanguage by rememberUpdatedState(preferredAudioLanguage)
    val subtitleLanguage by rememberUpdatedState(preferredSubtitleLanguage)
    val savePosition by rememberUpdatedState(onSavePosition)
    val currentAutoplay by rememberUpdatedState(autoplay)
    val currentHasNext by rememberUpdatedState(hasNext)
    val currentOnAutoNext by rememberUpdatedState(onAutoNext)
    val currentOnAutoAdvanceSettled by rememberUpdatedState(onAutoAdvanceSettled)
    val currentOnStartHandled by rememberUpdatedState(onStartHandled)
    var autoAdvanced by remember(content) { mutableStateOf(false) }
    var endedNaturally by remember(content) { mutableStateOf(false) }

    val rememberPosition: (Player) -> Unit = { current ->
        val duration = current.duration
        if (duration != C.TIME_UNSET && duration > 0) {
            val position = if (endedNaturally || current.playbackState == Player.STATE_ENDED) {
                duration
            } else {
                current.currentPosition
            }
            savePosition(position, duration)
        }
    }

    val holder = remember(content) { mutableStateOf<ExoPlayer?>(null) }
    val streamSession = remember(content) { dataSourceFactory.newSession() }
    val player = holder.value
    val failedDecoders = remember(content) { mutableSetOf<String>() }

    LaunchedEffect(holder, isActivePage) {
        if (!isActivePage || holder.value != null) return@LaunchedEffect

        val startAt = resumePosition()
        val renderers = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                MediaCodecSelector.DEFAULT
                    .getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
                    .filterNot { it.name in failedDecoders }
            }
        val loadControl = DefaultLoadControl.Builder()
            .setTargetBufferBytes(MAX_BUFFER_BYTES)
            .build()
        val builder = ExoPlayer.Builder(context, renderers).setLoadControl(loadControl)

        holder.value = builder.build().apply {
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setPreferredAudioLanguage(audioLanguage.ifEmpty { null })
                .setPreferredTextLanguage(subtitleLanguage.ifEmpty { null })
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, subtitleLanguage.isEmpty())
                .build()

            when (content) {
                is PreviewContent.LocalMedia -> {
                    setMediaItem(MediaItem.fromUri(Uri.fromFile(File(content.path))))
                }

                is PreviewContent.StreamedMedia -> {
                    val factory = if (content.parts.isNotEmpty()) {
                        dataSourceFactory.createParted(
                            parts = content.parts,
                            encrypted = content.encrypted,
                            chatId = content.chatId,
                            session = streamSession
                        )
                    } else {
                        dataSourceFactory.create(content.remoteFileId, streamSession)
                    }

                    val source = ProgressiveMediaSource.Factory(factory)
                        .createMediaSource(MediaItem.fromUri("telegram://stream"))
                    setMediaSource(source)
                }

                else -> Unit
            }

            if (startAt > 0) seekTo(startAt)
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(holder) {
        onDispose {
            holder.value?.let { current ->
                rememberPosition(current)
                current.release()
            }
            streamSession.close()
        }
    }

    DisposableEffect(player, isActivePage) {
        if (!isActivePage) player?.let { current ->
            current.pause()
            rememberPosition(current)
        }

        onDispose { }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val backgroundAllowed by rememberUpdatedState(allowBackgroundPlayback)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                holder.value?.let { current ->
                    if (!backgroundAllowed) current.pause()
                    rememberPosition(current)
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val audioOnly = when (content) {
        is PreviewContent.LocalMedia -> content.isAudio
        is PreviewContent.StreamedMedia -> content.isAudio
        else -> false
    }

    var interactionTick by remember { mutableIntStateOf(0) }
    var locked by remember(content) { mutableStateOf(false) }
    var lockHintVisible by remember(content) { mutableStateOf(false) }
    val visibleControls by rememberUpdatedState(controlsVisible)
    var resizeMode by session::resizeMode

    LaunchedEffect(player) { player?.setPlaybackSpeed(session.speed) }

    var playing by remember(player) { mutableStateOf(player?.isPlaying == true) }
    var sized by remember(player) { mutableStateOf((player?.videoSize?.width ?: 0) > 0) }
    var videoRatio by remember(player) {
        mutableStateOf(player?.videoSize?.toRational())
    }
    var decoderFailed by remember(player) { mutableStateOf(false) }
    var playbackFailed by remember(player) { mutableStateOf(false) }

    DisposableEffect(player) {
        if (player == null) return@DisposableEffect onDispose { }

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                if (isPlaying) {
                    endedNaturally = false
                    currentOnAutoAdvanceSettled()
                } else {
                    rememberPosition(player)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && endedNaturally) {
                    endedNaturally = false
                }
                if (playbackState != Player.STATE_ENDED) return

                val cleanFinish = player.playWhenReady && !decoderFailed && !playbackFailed
                if (cleanFinish) {
                    endedNaturally = true
                    rememberPosition(player)
                }

                val canAutoplay = currentAutoplay && currentHasNext && activePage
                val playerReady = player.repeatMode != Player.REPEAT_MODE_ONE && !autoAdvanced
                if (cleanFinish && canAutoplay && playerReady) {
                    autoAdvanced = true
                    currentOnAutoNext()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK && newPosition.positionMs < player.duration) {
                    endedNaturally = false
                    autoAdvanced = false
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                sized = videoSize.width > 0 && videoSize.height > 0
                videoRatio = videoSize.toRational()
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (tracks.containsType(C.TRACK_TYPE_VIDEO) &&
                    !tracks.isTypeSupported(C.TRACK_TYPE_VIDEO, true)
                ) {
                    player.pause()
                    decoderFailed = true
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                SafeLog.w(TAG, "Playback error ${error.errorCodeName}", error)
                currentOnAutoAdvanceSettled()
                when (error.errorCode) {
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED -> {
                        decoderFailed = true
                    }

                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED -> {
                        val decoder = error.failedDecoderName()
                        if (decoder != null && failedDecoders.add(decoder)) {
                            player.prepare()
                        } else {
                            decoderFailed = true
                        }
                    }

                    else -> playbackFailed = true
                }
            }
        }

        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // Must run after the listener above is attached so seeking out of STATE_ENDED resets flags.
    LaunchedEffect(player, isActivePage, startRequested) {
        if (player == null || !isActivePage || !startRequested) return@LaunchedEffect
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        player.play()
        currentOnStartHandled()
    }

    LaunchedEffect(controlsVisible, controlsHeld, playing, interactionTick, activePage, audioOnly) {
        if (!controlsVisible || controlsHeld || !playing || !activePage || audioOnly) {
            return@LaunchedEffect
        }

        delay(CONTROLLER_TIMEOUT_MS.milliseconds)
        notifyControls(false)
    }

    LaunchedEffect(locked, lockHintVisible) {
        if (!locked) {
            lockHintVisible = false
            return@LaunchedEffect
        }

        if (!lockHintVisible) return@LaunchedEffect
        delay(CONTROLLER_TIMEOUT_MS.milliseconds)
        lockHintVisible = false
    }

    val pipController = koinInject<PipController>()
    val inPipMode by pipController.inPipMode.collectAsStateWithLifecycle()
    val pipAvailable by pipController.available.collectAsStateWithLifecycle()

    val pipOwner = remember { Any() }

    DisposableEffect(pipController, pipOwner, videoRatio, activePage, audioOnly) {
        pipController.offerVideo(pipOwner, videoRatio.takeIf { activePage && !audioOnly })
        onDispose { pipController.offerVideo(pipOwner, null) }
    }

    val activity = LocalActivity.current
    val glass = LocalLiquidGlass.current

    DisposableEffect(activity, playing, activePage, audioOnly) {
        val window = activity?.window
        val holding = playing && activePage && !audioOnly
        if (holding) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        onDispose {
            if (holding) window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < LIGHT_LUMINANCE
    val stageColor = when {
        audioOnly -> ComposeColor.Transparent
        darkTheme -> ComposeColor.Black
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val tv = rememberIsTv()
    val stageFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    var focusPlayOnShow by remember { mutableStateOf(false) }

    LaunchedEffect(tv, isActivePage, controlsVisible, player) {
        if (!tv || !isActivePage || player == null) return@LaunchedEffect

        if (!controlsVisible) {
            runCatching { stageFocus.requestFocus() }
        } else if (focusPlayOnShow) {
            focusPlayOnShow = false
            withFrameNanos { }
            runCatching { playFocus.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(stageColor)
            .focusRequester(stageFocus)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                interactionTick++

                val current = player ?: return@onPreviewKeyEvent false
                val action = RemoteKeys.playerAction(
                    event.nativeKeyEvent.keyCode,
                    controlsVisible = visibleControls || locked
                ) ?: return@onPreviewKeyEvent false

                when (action) {
                    RemoteAction.TOGGLE_PLAY ->
                        if (current.isPlaying) current.pause() else current.play()

                    RemoteAction.PLAY -> current.play()
                    RemoteAction.PAUSE -> current.pause()
                    RemoteAction.SEEK_BACK -> current.seekTo(
                        (current.currentPosition - SEEK_STEP_MS).coerceAtLeast(0)
                    )

                    RemoteAction.SEEK_FORWARD -> current.seekTo(
                        (current.currentPosition + SEEK_STEP_MS)
                            .coerceAtMost(current.duration.coerceAtLeast(0))
                    )

                    RemoteAction.SHOW_CONTROLS -> {
                        focusPlayOnShow = true
                        notifyControls(true)
                    }
                }

                true
            }
            .focusable()
    ) {
        if (audioOnly && player != null) {
            AudioStage(
                player = player,
                fallbackTitle = title,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (!audioOnly && player != null) {
            key(glass) {
                AndroidView(
                    factory = { viewContext ->
                        createPlayerView(viewContext, glass).apply {
                            useController = false
                            this.player = player
                            setBackgroundColor(Color.TRANSPARENT)
                            setShutterBackgroundColor(Color.TRANSPARENT)
                        }
                    },
                    update = { view ->
                        view.player = player
                        view.resizeMode = when (resizeMode) {
                            PlayerResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            PlayerResizeMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            PlayerResizeMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (!audioOnly && !sized) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(stageColor)
            ) {
                AsyncImage(
                    model = ThumbnailModel(fileId),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (decoderFailed || playbackFailed) {
            Column(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f))
                    .padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.error
                )

                Text(
                    text = stringResource(
                        if (decoderFailed) {
                            Res.string.player_codec_unsupported
                        } else {
                            Res.string.player_playback_failed
                        }
                    ),
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (playbackFailed && player != null) {
                    Button(
                        onClick = {
                            playbackFailed = false
                            player.prepare()
                            player.play()
                        },
                        modifier = Modifier.padding(top = 20.dp),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(stringResource(Res.string.common_retry))
                    }
                }
            }
        }

        if (!inPipMode) {
            PlayerGestureArea(
                onTap = {
                    if (locked) {
                        lockHintVisible = !lockHintVisible
                    } else {
                        notifyControls(!visibleControls)
                    }
                },
                onAdjustStart = { if (visibleControls) notifyControls(false) },
                dragEnabled = !locked && !audioOnly,
                chromeVisible = controlsVisible,
                modifier = Modifier.matchParentSize()
            )
        }

        if (player != null) {
            PlayerControls(
                player = player,
                session = session,
                visible = controlsVisible &&
                        !locked &&
                        !inPipMode &&
                        !decoderFailed &&
                        !playbackFailed,
                audioOnly = audioOnly,
                resizeMode = resizeMode,
                onCycleResizeMode = { resizeMode = resizeMode.next() },
                onInteraction = { interactionTick++ },
                onEnterPip = activity
                    ?.takeIf { pipAvailable }
                    ?.let { host -> { pipController.enter(host) } },
                onLock = {
                    locked = true
                    lockHintVisible = true
                    notifyControls(false)
                },
                onPreferredAudioLanguage = onPreferredAudioLanguage,
                onPreferredSubtitleLanguage = onPreferredSubtitleLanguage,
                playFocusRequester = playFocus,
                showMediaNavigation = showMediaNavigation,
                hasPrevious = hasPrevious,
                hasNext = hasNext,
                onPrevious = onPrevious,
                onNext = onNext
            )
        }

        if (locked) {
            AnimatedVisibility(
                visible = lockHintVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .navigationBarsPadding()
                    .padding(start = 24.dp)
            ) {
                IconTooltip(label = stringResource(Res.string.player_unlock_controls)) {
                    FilledIconButton(
                        onClick = {
                            locked = false
                            lockHintVisible = false
                            notifyControls(true)
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ComposeColor.Black.copy(alpha = LOCK_ALPHA),
                            contentColor = ComposeColor.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LockOpen,
                            contentDescription = stringResource(Res.string.player_unlock_controls)
                        )
                    }
                }
            }
        }
    }
}

private fun VideoSize.toRational(): Rational? =
    if (width > 0 && height > 0) Rational(width, height) else null

private const val TAG = "MediaPlayer"
private const val CONTROLLER_TIMEOUT_MS = 3_000L
private const val SEEK_STEP_MS = 10_000L
private const val MAX_BUFFER_BYTES = 32 * 1024 * 1024
private const val LOCK_ALPHA = 0.7f
private const val LIGHT_LUMINANCE = 0.5f

@OptIn(UnstableApi::class)
private fun PlaybackException.failedDecoderName(): String? =
    generateSequence<Throwable>(this) { it.cause }
        .firstNotNullOfOrNull { cause ->
            when (cause) {
                is MediaCodecRenderer.DecoderInitializationException -> cause.codecInfo?.name
                is MediaCodecDecoderException -> cause.codecInfo?.name
                else -> null
            }
        }

private fun createPlayerView(context: Context, textureSurface: Boolean): PlayerView =
    if (textureSurface) {
        LayoutInflater.from(context).inflate(R.layout.texture_player_view, null) as PlayerView
    } else {
        PlayerView(context)
    }
