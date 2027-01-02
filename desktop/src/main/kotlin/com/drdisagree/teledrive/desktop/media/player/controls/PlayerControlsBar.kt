package com.drdisagree.teledrive.desktop.media.player.controls

import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SubtitlesOff
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.desktop.ui.LocalFullscreenController
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.player_audio_track
import com.drdisagree.teledrive.resources.player_exit_full_screen
import com.drdisagree.teledrive.resources.player_full_screen
import com.drdisagree.teledrive.resources.player_hide_subtitles
import com.drdisagree.teledrive.resources.player_mute
import com.drdisagree.teledrive.resources.player_next
import com.drdisagree.teledrive.resources.player_pause
import com.drdisagree.teledrive.resources.player_play
import com.drdisagree.teledrive.resources.player_previous
import com.drdisagree.teledrive.resources.player_repeat_off
import com.drdisagree.teledrive.resources.player_repeat_one
import com.drdisagree.teledrive.resources.player_replay
import com.drdisagree.teledrive.resources.player_scaling
import com.drdisagree.teledrive.resources.player_show_subtitles
import com.drdisagree.teledrive.resources.player_skip_back
import com.drdisagree.teledrive.resources.player_skip_forward
import com.drdisagree.teledrive.resources.player_subtitles_off
import com.drdisagree.teledrive.resources.player_track
import com.drdisagree.teledrive.resources.player_unmute
import org.jetbrains.compose.resources.stringResource
import uk.co.caprica.vlcj.player.base.MediaPlayer
import com.drdisagree.teledrive.desktop.media.player.SKIP_MS
import com.drdisagree.teledrive.desktop.media.player.VideoScaling
import com.drdisagree.teledrive.desktop.media.player.VlcTrack
import com.drdisagree.teledrive.desktop.media.player.audioTracks
import com.drdisagree.teledrive.desktop.media.player.textTracks

@Composable
internal fun PlayerControlsBar(
    player: MediaPlayer,
    isAudio: Boolean,
    playing: Boolean,
    finished: Boolean,
    timeMs: Long,
    durationMs: Long,
    muted: Boolean,
    rate: Float,
    repeatOne: Boolean,
    trackTick: Int,
    scaling: VideoScaling,
    onInteraction: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleMute: () -> Unit,
    onRate: (Float) -> Unit,
    onToggleRepeat: () -> Unit,
    onSelectAudioTrack: (VlcTrack) -> Unit,
    onSelectTextTrack: (VlcTrack?) -> Unit,
    onScaling: (VideoScaling) -> Unit,
    showMediaNavigation: Boolean = false,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {}
) {
    var showRateMenu by remember { mutableStateOf(false) }
    var showAudioMenu by remember { mutableStateOf(false) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    var scrubTarget by remember { mutableStateOf<Float?>(null) }

    val fullscreen = LocalFullscreenController.current
    val density = LocalDensity.current
    var barWidth by remember { mutableStateOf(SKIP_BUTTONS_MIN_WIDTH) }
    val showSkipButtons = barWidth >= SKIP_BUTTONS_MIN_WIDTH
    val trackWord = stringResource(Res.string.player_track)
    val audioTracks = remember(player, trackTick) { player.audioTracks(trackWord) }
    val textTracks = remember(player, trackTick) { player.textTracks(trackWord) }
    val subtitlesOn = textTracks.any { it.selected }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val seekRange = 0f..durationMs.coerceAtLeast(1).toFloat()
            val seekState = remember(seekRange) { SliderState(trackRange = seekRange) }
            seekState.value = scrubTarget ?: if (durationMs > 0) timeMs.toFloat() else 0f

            Slider(
                state = seekState,
                onValueChange = { value ->
                    onInteraction()
                    scrubTarget = value
                },
                onValueChangeFinished = {
                    scrubTarget?.let { target -> onSeekTo(target.toLong()) }
                    scrubTarget = null
                },
                thumb = {
                    Box(
                        modifier = Modifier
                            .size(width = THUMB_WIDTH, height = THUMB_HEIGHT)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        barWidth = with(density) { size.width.toDp() }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showMediaNavigation) {
                    IconTooltip(label = stringResource(Res.string.player_previous)) {
                        IconButton(
                            onClick = {
                                onInteraction()
                                onPrevious()
                            },
                            enabled = hasPrevious
                        ) {
                            Icon(
                                Icons.Filled.SkipPrevious,
                                contentDescription = stringResource(Res.string.player_previous),
                                tint = if (hasPrevious) {
                                    Color.White
                                } else {
                                    Color.White.copy(alpha = DISABLED_ICON_ALPHA)
                                }
                            )
                        }
                    }
                }

                if (showSkipButtons) {
                    IconTooltip(label = stringResource(Res.string.player_skip_back)) {
                        IconButton(onClick = {
                            onInteraction()
                            onSeekTo((timeMs - SKIP_MS).coerceAtLeast(0))
                        }) {
                            Icon(
                                Icons.Filled.Replay10,
                                contentDescription = stringResource(Res.string.player_skip_back),
                                tint = Color.White
                            )
                        }
                    }
                }

                val playPauseLabel = stringResource(
                    when {
                        finished -> Res.string.player_replay
                        playing -> Res.string.player_pause
                        else -> Res.string.player_play
                    }
                )
                IconTooltip(label = playPauseLabel) {
                    IconButton(onClick = {
                        onInteraction()
                        onPlayPause()
                    }) {
                        Icon(
                            imageVector = when {
                                finished -> Icons.Filled.Replay
                                playing -> Icons.Filled.Pause
                                else -> Icons.Filled.PlayArrow
                            },
                            contentDescription = playPauseLabel,
                            tint = Color.White
                        )
                    }
                }

                if (showSkipButtons) {
                    IconTooltip(label = stringResource(Res.string.player_skip_forward)) {
                        IconButton(onClick = {
                            onInteraction()
                            onSeekTo((timeMs + SKIP_MS).coerceAtMost(durationMs))
                        }) {
                            Icon(
                                Icons.Filled.Forward10,
                                contentDescription = stringResource(Res.string.player_skip_forward),
                                tint = Color.White
                            )
                        }
                    }
                }

                if (showMediaNavigation) {
                    IconTooltip(label = stringResource(Res.string.player_next)) {
                        IconButton(
                            onClick = {
                                onInteraction()
                                onNext()
                            },
                            enabled = hasNext
                        ) {
                            Icon(
                                Icons.Filled.SkipNext,
                                contentDescription = stringResource(Res.string.player_next),
                                tint = if (hasNext) {
                                    Color.White
                                } else {
                                    Color.White.copy(alpha = DISABLED_ICON_ALPHA)
                                }
                            )
                        }
                    }
                }

                Text(
                    text = Formatters.duration(scrubTarget?.toLong() ?: timeMs) +
                            " / " + Formatters.duration(durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )

                Box(modifier = Modifier.weight(1f))

                Box {
                    TextButton(onClick = {
                        onInteraction()
                        showRateMenu = true
                    }) {
                        Text(text = "${rate}x", color = Color.White)
                    }

                    GlassDropdownMenu(
                        expanded = showRateMenu,
                        onDismissRequest = { showRateMenu = false }
                    ) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { value ->
                            DropdownMenuItem(
                                text = { Text("${value}x") },
                                onClick = {
                                    showRateMenu = false
                                    onRate(value)
                                }
                            )
                        }
                    }
                }

                val repeatLabel = stringResource(
                    if (repeatOne) Res.string.player_repeat_one else Res.string.player_repeat_off
                )
                IconTooltip(label = repeatLabel) {
                    IconButton(onClick = {
                        onInteraction()
                        onToggleRepeat()
                    }) {
                        Icon(
                            imageVector = if (repeatOne) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = repeatLabel,
                            tint = if (repeatOne) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                }

                if (!isAudio) {
                    Box {
                        val subtitlesLabel = stringResource(
                            if (subtitlesOn) {
                                Res.string.player_hide_subtitles
                            } else {
                                Res.string.player_show_subtitles
                            }
                        )

                        IconTooltip(label = subtitlesLabel) {
                            IconButton(
                                onClick = {
                                    onInteraction()
                                    showSubtitleMenu = true
                                },
                                enabled = textTracks.isNotEmpty()
                            ) {
                                Icon(
                                    imageVector = if (subtitlesOn) {
                                        Icons.Filled.Subtitles
                                    } else {
                                        Icons.Filled.SubtitlesOff
                                    },
                                    contentDescription = subtitlesLabel,
                                    tint = if (textTracks.isEmpty()) {
                                        Color.White.copy(alpha = 0.4f)
                                    } else {
                                        Color.White
                                    }
                                )
                            }
                        }

                        GlassDropdownMenu(
                            expanded = showSubtitleMenu,
                            onDismissRequest = { showSubtitleMenu = false }
                        ) {
                            TrackMenuItem(
                                label = stringResource(Res.string.player_subtitles_off),
                                selected = !subtitlesOn,
                                onClick = {
                                    showSubtitleMenu = false
                                    onSelectTextTrack(null)
                                }
                            )

                            textTracks.forEach { track ->
                                TrackMenuItem(
                                    label = track.label,
                                    selected = track.selected,
                                    onClick = {
                                        showSubtitleMenu = false
                                        onSelectTextTrack(track)
                                    }
                                )
                            }
                        }
                    }
                }

                Box {
                    IconTooltip(label = stringResource(Res.string.player_audio_track)) {
                        IconButton(
                            onClick = {
                                onInteraction()
                                showAudioMenu = true
                            },
                            enabled = audioTracks.isNotEmpty()
                        ) {
                            Icon(
                                Icons.Filled.Audiotrack,
                                contentDescription = stringResource(Res.string.player_audio_track),
                                tint = if (audioTracks.isEmpty()) {
                                    Color.White.copy(alpha = 0.4f)
                                } else {
                                    Color.White
                                }
                            )
                        }
                    }

                    GlassDropdownMenu(
                        expanded = showAudioMenu,
                        onDismissRequest = { showAudioMenu = false }
                    ) {
                        audioTracks.forEach { track ->
                            TrackMenuItem(
                                label = track.label,
                                selected = track.selected,
                                onClick = {
                                    showAudioMenu = false
                                    onSelectAudioTrack(track)
                                }
                            )
                        }
                    }
                }

                if (!isAudio) {
                    IconTooltip(label = stringResource(Res.string.player_scaling)) {
                        IconButton(onClick = {
                            onInteraction()
                            onScaling(scaling.next())
                        }) {
                            Icon(
                                imageVector = when (scaling) {
                                    VideoScaling.FIT -> Icons.Filled.FitScreen
                                    VideoScaling.ZOOM -> Icons.Filled.ZoomOutMap
                                    VideoScaling.FILL -> Icons.Filled.Fullscreen
                                },
                                contentDescription = stringResource(Res.string.player_scaling),
                                tint = Color.White
                            )
                        }
                    }
                }

                val muteLabel = stringResource(
                    if (muted) Res.string.player_unmute else Res.string.player_mute
                )

                IconTooltip(label = muteLabel) {
                    IconButton(onClick = {
                        onInteraction()
                        onToggleMute()
                    }) {
                        Icon(
                            imageVector = if (muted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = muteLabel,
                            tint = Color.White
                        )
                    }
                }

                fullscreen?.let { controller ->
                    val fullscreenLabel = stringResource(
                        if (controller.isFullscreen()) {
                            Res.string.player_exit_full_screen
                        } else {
                            Res.string.player_full_screen
                        }
                    )

                    IconTooltip(label = fullscreenLabel) {
                        IconButton(onClick = {
                            onInteraction()
                            controller.toggle()
                        }) {
                            Icon(
                                imageVector = if (controller.isFullscreen()) {
                                    Icons.Filled.FullscreenExit
                                } else {
                                    Icons.Filled.Fullscreen
                                },
                                contentDescription = fullscreenLabel,
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val DISABLED_ICON_ALPHA = 0.4f
private val SKIP_BUTTONS_MIN_WIDTH = 600.dp
private val THUMB_WIDTH = 5.dp
private val THUMB_HEIGHT = 26.dp
