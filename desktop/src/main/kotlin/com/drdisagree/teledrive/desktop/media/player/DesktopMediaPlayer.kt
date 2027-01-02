package com.drdisagree.teledrive.desktop.media.player

import com.drdisagree.teledrive.core.common.SafeLog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.desktop.ui.LocalFullscreenController
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_try_again
import com.drdisagree.teledrive.resources.player_track
import com.drdisagree.teledrive.resources.preview_stream_failed
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import uk.co.caprica.vlcj.media.TrackType
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import com.drdisagree.teledrive.desktop.media.player.controls.PlayerControlsBar

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DesktopMediaPlayer(
    mrl: String,
    isAudio: Boolean,
    modifier: Modifier = Modifier,
    autoplay: Boolean = false,
    showMediaNavigation: Boolean = false,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    preferredAudioLanguage: String = "",
    preferredSubtitleLanguage: String = "",
    onPreferredAudioLanguage: (String) -> Unit = {},
    onPreferredSubtitleLanguage: (String) -> Unit = {},
    onControlsVisibilityChange: (Boolean) -> Unit = {},
    resumePosition: suspend () -> Long = { 0L },
    onSavePosition: (Long, Long) -> Unit = { _, _ -> }
) {
    val factory = VlcPlayback.factory ?: return
    val savePosition by rememberUpdatedState(onSavePosition)

    var frame by remember { mutableStateOf<ImageBitmap?>(null) }
    var playing by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(true) }
    var failed by remember(mrl) { mutableStateOf(false) }
    var timeMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var muted by remember { mutableStateOf(false) }
    var rate by remember { mutableStateOf(1.0f) }
    var repeatOne by remember { mutableStateOf(false) }
    var trackTick by remember { mutableIntStateOf(0) }
    var scaling by remember { mutableStateOf(VideoScaling.FIT) }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var autoAdvanced by remember(mrl) { mutableStateOf(false) }
    var playedSinceStart by remember(mrl) { mutableStateOf(false) }
    var endedNaturally by remember(mrl) { mutableStateOf(false) }
    var pendingFinish by remember(mrl) { mutableStateOf(false) }
    val events = remember(mrl) { Channel<VlcPlayerEvent>(Channel.UNLIMITED) }

    val player = remember(mrl) {
        factory.mediaPlayers().newEmbeddedMediaPlayer().apply {
            if (!isAudio) videoSurface().set(composeVideoSurface { frame = it })

            events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
                override fun playing(mediaPlayer: MediaPlayer) {
                    events.trySend(VlcPlayerEvent.PLAYING)
                }

                override fun elementaryStreamAdded(
                    mediaPlayer: MediaPlayer,
                    type: TrackType,
                    id: Int
                ) {
                    events.trySend(VlcPlayerEvent.TRACK_ADDED)
                }

                override fun paused(mediaPlayer: MediaPlayer) {
                    events.trySend(VlcPlayerEvent.PAUSED)
                }

                override fun finished(mediaPlayer: MediaPlayer) {
                    events.trySend(VlcPlayerEvent.FINISHED)
                }

                override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
                    buffering = newCache < 100f
                }

                override fun timeChanged(mediaPlayer: MediaPlayer, newTime: Long) {
                    timeMs = newTime
                }

                override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) {
                    durationMs = newLength
                }

                override fun error(mediaPlayer: MediaPlayer) {
                    SafeLog.w(TAG, "VLC playback error")
                    events.trySend(VlcPlayerEvent.ERROR)
                }
            })
        }
    }

    val currentAutoplay by rememberUpdatedState(autoplay)
    val currentHasNext by rememberUpdatedState(hasNext)
    val currentOnNext by rememberUpdatedState(onNext)
    val currentRepeatOne by rememberUpdatedState(repeatOne)

    // VLC delivers callbacks on a native thread, so lifecycle decisions run here on the UI thread.
    LaunchedEffect(mrl, events) {
        for (event in events) {
            when (event) {
                VlcPlayerEvent.PLAYING -> {
                    playing = true
                    finished = false
                    buffering = false
                    playedSinceStart = true
                    endedNaturally = false
                    pendingFinish = false
                    trackTick++
                }

                VlcPlayerEvent.TRACK_ADDED -> trackTick++

                VlcPlayerEvent.PAUSED -> {
                    playing = false
                    playedSinceStart = false
                    pendingFinish = false
                    savePosition(timeMs, durationMs)
                }

                VlcPlayerEvent.FINISHED -> {
                    playing = false
                    finished = true
                    if (!failed && playedSinceStart) {
                        endedNaturally = true
                        pendingFinish = true
                    }
                }

                VlcPlayerEvent.ERROR -> {
                    playing = false
                    finished = true
                    buffering = false
                    failed = true
                    playedSinceStart = false
                    endedNaturally = false
                    pendingFinish = false
                }
            }
        }
    }

    // Let a trailing VLC error cancel the finish before clearing resume position or advancing.
    LaunchedEffect(pendingFinish) {
        if (!pendingFinish) return@LaunchedEffect
        delay(FINISH_SETTLE_MS.milliseconds)
        if (failed || !endedNaturally) return@LaunchedEffect

        pendingFinish = false
        if (durationMs > 0) savePosition(durationMs, durationMs)

        val autoEnabled = currentAutoplay && currentHasNext && !currentRepeatOne
        if (autoEnabled && !autoAdvanced) {
            autoAdvanced = true
            currentOnNext()
        }
    }

    val awakeOwner = remember(mrl) { Any() }

    DisposableEffect(playing, isAudio, awakeOwner) {
        ScreenAwake.keepAwake(awakeOwner, playing && !isAudio)
        onDispose { ScreenAwake.keepAwake(awakeOwner, false) }
    }

    val fullscreenController = LocalFullscreenController.current
    var demuxOptions by remember(mrl) { mutableStateOf(emptyArray<String>()) }

    LaunchedEffect(mrl) {
        if (!isAudio) {
            demuxOptions = withContext(Dispatchers.IO) { FragmentedMp4.playbackOptions(mrl) }
        }

        val startAt = resumePosition()
        if (startAt > 0) {
            player.media().play(mrl, ":start-time=${startAt / 1000.0}", *demuxOptions)
        } else {
            player.media().play(mrl, *demuxOptions)
        }
    }

    LaunchedEffect(mrl, buffering, timeMs, failed) {
        if (!buffering || failed) return@LaunchedEffect

        delay(STALL_TIMEOUT_MS.milliseconds)
        SafeLog.w(TAG, "Playback stalled")
        buffering = false
        failed = true
        playedSinceStart = false
        endedNaturally = false
        pendingFinish = false
    }

    DisposableEffect(mrl) {
        onDispose {
            val saveAt = if (endedNaturally && durationMs > 0) durationMs else timeMs
            savePosition(saveAt, durationMs)
            events.close()
            VlcPlayback.releaseInBackground(player)
        }
    }

    val trackWord = stringResource(Res.string.player_track)
    var languagesApplied by remember(mrl) { mutableStateOf(false) }

    LaunchedEffect(mrl, trackTick, preferredAudioLanguage, preferredSubtitleLanguage) {
        if (languagesApplied || trackTick == 0) return@LaunchedEffect

        val audio = player.audioTracks(trackWord)
        val text = player.textTracks(trackWord)
        if (audio.isEmpty() && text.isEmpty()) return@LaunchedEffect

        languagesApplied = true

        if (preferredAudioLanguage.isNotEmpty()) {
            audio.firstOrNull { it.language == preferredAudioLanguage }
                ?.let { player.audio().setTrack(it.id) }
        }

        if (preferredSubtitleLanguage.isNotEmpty()) {
            text.firstOrNull { it.language == preferredSubtitleLanguage }
                ?.let { player.subpictures().setTrack(it.id) }
        }

        trackTick++
    }

    LaunchedEffect(playing, interactionTick) {
        if (!playing) {
            controlsVisible = true
            onControlsVisibilityChange(true)
            return@LaunchedEffect
        }

        controlsVisible = true
        onControlsVisibilityChange(true)
        delay(CONTROLS_HIDE_DELAY_MS.milliseconds)
        controlsVisible = false
        onControlsVisibilityChange(false)
    }

    val playPause = {
        when {
            finished -> {
                finished = false
                endedNaturally = false
                pendingFinish = false
                autoAdvanced = false
                player.controls().play()
            }

            playing -> player.controls().pause()
            else -> player.controls().play()
        }
    }

    val seekTo: (Long) -> Unit = { target ->
        val limit = durationMs.coerceAtLeast(0L)
        val clamped = target.coerceIn(0L, limit)
        if (clamped < durationMs) {
            finished = false
            endedNaturally = false
            pendingFinish = false
            autoAdvanced = false
        }
        player.controls().setTime(clamped)
    }

    val toggleMute = {
        muted = !muted
        player.audio().isMute = muted
    }

    val playerKeys = LocalPlayerKeys.current
    val currentTimeMs by rememberUpdatedState(timeMs)
    val currentSeekTo by rememberUpdatedState(seekTo)
    val currentPlayPause by rememberUpdatedState(playPause)
    val currentToggleMute by rememberUpdatedState(toggleMute)

    DisposableEffect(playerKeys, player) {
        val handler: (KeyEvent) -> Boolean = handler@{ event ->
            if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) {
                return@handler false
            }

            val handled = when (event.key) {
                Key.Spacebar, Key.K -> {
                    currentPlayPause()
                    true
                }

                Key.DirectionLeft, Key.DirectionRight -> {
                    val step = if (event.key == Key.DirectionLeft) -SKIP_MS else SKIP_MS
                    currentSeekTo(currentTimeMs + step)
                    true
                }

                Key.DirectionUp, Key.DirectionDown -> {
                    val step = if (event.key == Key.DirectionUp) VOLUME_STEP else -VOLUME_STEP
                    val volume = (player.audio().volume() + step).coerceIn(0, MAX_VOLUME)
                    player.audio().setVolume(volume)
                    if (muted && step > 0) currentToggleMute()
                    true
                }

                Key.M -> {
                    currentToggleMute()
                    true
                }

                Key.F -> {
                    if (!isAudio) fullscreenController?.toggle?.invoke()
                    !isAudio
                }

                Key.Escape -> {
                    val controller = fullscreenController
                    if (controller != null && controller.isFullscreen()) {
                        controller.toggle()
                        true
                    } else {
                        false
                    }
                }

                else -> false
            }

            if (handled) interactionTick++
            handled
        }

        playerKeys?.handler = handler
        onDispose { if (playerKeys?.handler === handler) playerKeys.handler = null }
    }

    val blankCursor = remember {
        PointerIcon(
            Toolkit.getDefaultToolkit().createCustomCursor(
                BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB),
                Point(0, 0),
                "blank"
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerHoverIcon(if (controlsVisible) PointerIcon.Default else blankCursor)
            .pointerInput(Unit) {
                var lastPosition = Offset.Unspecified

                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val position = event.changes.firstOrNull()?.position ?: continue

                        when (event.type) {
                            PointerEventType.Press -> interactionTick++

                            PointerEventType.Move -> {
                                if (lastPosition != Offset.Unspecified &&
                                    (position - lastPosition).getDistance() > MOVE_THRESHOLD_PX
                                ) {
                                    interactionTick++
                                }

                                lastPosition = position
                            }

                            else -> Unit
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (isAudio) {
            Icon(
                imageVector = Icons.Filled.Audiotrack,
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            frame?.let { current ->
                Image(
                    bitmap = current,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = scaling.contentScale
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(fullscreenController) {
                        detectTapGestures(onDoubleTap = { fullscreenController?.toggle?.invoke() })
                    }
            )
        }

        if (buffering && !finished && !failed) {
            CircularWavyProgressIndicator(modifier = Modifier.size(56.dp))
        }

        if (failed) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.preview_stream_failed),
                    color = Color.White
                )

                Button(onClick = {
                    failed = false
                    finished = false
                    playedSinceStart = false
                    endedNaturally = false
                    pendingFinish = false
                    autoAdvanced = false
                    buffering = true
                    player.media().play(mrl, ":start-time=${timeMs / 1000.0}", *demuxOptions)
                }) {
                    Text(stringResource(Res.string.common_try_again))
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible || isAudio,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            PlayerControlsBar(
                player = player,
                isAudio = isAudio,
                playing = playing,
                finished = finished,
                timeMs = timeMs,
                durationMs = durationMs,
                muted = muted,
                rate = rate,
                repeatOne = repeatOne,
                trackTick = trackTick,
                scaling = scaling,
                onSelectAudioTrack = { track ->
                    player.audio().setTrack(track.id)
                    onPreferredAudioLanguage(track.language)
                    trackTick++
                },
                onSelectTextTrack = { track ->
                    player.subpictures().setTrack(track?.id ?: VLC_TRACK_DISABLED)
                    onPreferredSubtitleLanguage(track?.language.orEmpty())
                    trackTick++
                },
                onInteraction = { interactionTick++ },
                onPlayPause = playPause,
                showMediaNavigation = showMediaNavigation,
                hasPrevious = hasPrevious,
                hasNext = hasNext,
                onPrevious = onPrevious,
                onNext = onNext,
                onSeekTo = seekTo,
                onToggleMute = toggleMute,
                onRate = { value ->
                    rate = value
                    player.controls().setRate(value)
                },
                onToggleRepeat = {
                    repeatOne = !repeatOne
                    player.controls().repeat = repeatOne
                },
                onScaling = { scaling = it }
            )
        }
    }
}

private const val TAG = "DesktopMediaPlayer"
private const val VOLUME_STEP = 10
private const val MAX_VOLUME = 200
private const val CONTROLS_HIDE_DELAY_MS = 3_000L
private const val FINISH_SETTLE_MS = 100L
private const val STALL_TIMEOUT_MS = 60_000L
private const val MOVE_THRESHOLD_PX = 4f
