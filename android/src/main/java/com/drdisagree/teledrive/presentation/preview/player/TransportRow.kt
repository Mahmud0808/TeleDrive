package com.drdisagree.teledrive.presentation.preview.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.player_next
import com.drdisagree.teledrive.resources.player_pause
import com.drdisagree.teledrive.resources.player_play
import com.drdisagree.teledrive.resources.player_previous
import com.drdisagree.teledrive.resources.player_replay
import com.drdisagree.teledrive.resources.preview_back_10_seconds
import com.drdisagree.teledrive.resources.preview_forward_10_seconds

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TransportRow(
    player: Player,
    playing: Boolean,
    ended: Boolean,
    waiting: Boolean,
    onInteraction: () -> Unit,
    playFocusRequester: FocusRequester?,
    showMediaNavigation: Boolean = false,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val spacing = if (showMediaNavigation) {
                ((maxWidth - FIVE_BUTTONS_WIDTH) / NAV_GAP_COUNT)
                    .coerceIn(MIN_TRANSPORT_GAP, MAX_TRANSPORT_GAP)
            } else {
                MAX_TRANSPORT_GAP
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showMediaNavigation) {
                    IconTooltip(label = stringResource(Res.string.player_previous)) {
                        IconButton(
                            onClick = {
                                onInteraction()
                                onPrevious()
                            },
                            enabled = hasPrevious,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = playerSurfaceColor().copy(alpha = TRANSPORT_ALPHA),
                                contentColor = playerContentColor(),
                                disabledContainerColor = playerSurfaceColor().copy(alpha = DISABLED_SURFACE_ALPHA),
                                disabledContentColor = playerContentColor().copy(alpha = DISABLED_CONTENT_ALPHA)
                            )
                        ) {
                            Icon(
                                Icons.Filled.SkipPrevious,
                                contentDescription = stringResource(Res.string.player_previous)
                            )
                        }
                    }
                }

                IconTooltip(label = stringResource(Res.string.preview_back_10_seconds)) {
                    IconButton(
                        onClick = {
                            onInteraction()
                            player.seekTo((player.currentPosition - SEEK_STEP_MS).coerceAtLeast(0))
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = playerSurfaceColor().copy(alpha = TRANSPORT_ALPHA),
                            contentColor = playerContentColor()
                        )
                    ) {
                        Icon(
                            Icons.Filled.Replay10,
                            contentDescription = stringResource(Res.string.preview_back_10_seconds)
                        )
                    }
                }

                PlayPauseButton(
                    playing = playing,
                    ended = ended,
                    waiting = waiting,
                    onClick = {
                        onInteraction()
                        togglePlayback(player, ended)
                    },
                    playFocusRequester = playFocusRequester
                )

                IconTooltip(label = stringResource(Res.string.preview_forward_10_seconds)) {
                    IconButton(
                        onClick = {
                            onInteraction()
                            val limit = player.duration.coerceAtLeast(0)
                            player.seekTo((player.currentPosition + SEEK_STEP_MS).coerceAtMost(limit))
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = playerSurfaceColor().copy(alpha = TRANSPORT_ALPHA),
                            contentColor = playerContentColor()
                        )
                    ) {
                        Icon(
                            Icons.Filled.Forward10,
                            contentDescription = stringResource(Res.string.preview_forward_10_seconds)
                        )
                    }
                }

                if (showMediaNavigation) {
                    IconTooltip(label = stringResource(Res.string.player_next)) {
                        IconButton(
                            onClick = {
                                onInteraction()
                                onNext()
                            },
                            enabled = hasNext,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = playerSurfaceColor().copy(alpha = TRANSPORT_ALPHA),
                                contentColor = playerContentColor(),
                                disabledContainerColor = playerSurfaceColor().copy(alpha = DISABLED_SURFACE_ALPHA),
                                disabledContentColor = playerContentColor().copy(alpha = DISABLED_CONTENT_ALPHA)
                            )
                        ) {
                            Icon(
                                Icons.Filled.SkipNext,
                                contentDescription = stringResource(Res.string.player_next)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun togglePlayback(player: Player, ended: Boolean) {
    when {
        ended -> {
            player.seekTo(0)
            player.play()
        }

        player.isPlaying -> player.pause()
        else -> player.play()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayPauseButton(
    playing: Boolean,
    ended: Boolean,
    waiting: Boolean,
    onClick: () -> Unit,
    playFocusRequester: FocusRequester?
) {
    val playLabel = when {
        ended -> stringResource(Res.string.player_replay)
        playing -> stringResource(Res.string.player_pause)
        else -> stringResource(Res.string.player_play)
    }

    IconTooltip(label = playLabel) {
        FilledIconButton(
            onClick = onClick,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = playerSurfaceColor().copy(alpha = TRANSPORT_ALPHA),
                contentColor = playerContentColor()
            ),
            modifier = Modifier
                .size(PLAY_BUTTON_SIZE)
                .then(
                    if (playFocusRequester != null) {
                        Modifier.focusRequester(playFocusRequester)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (waiting) {
                LoadingIndicator(
                    color = LocalContentColor.current,
                    modifier = Modifier.size(PLAY_ICON_SIZE)
                )
            } else {
                Icon(
                    imageVector = when {
                        ended -> Icons.Filled.Replay
                        playing -> Icons.Filled.Pause
                        else -> Icons.Filled.PlayArrow
                    },
                    contentDescription = playLabel,
                    modifier = Modifier.size(PLAY_ICON_SIZE)
                )
            }
        }
    }
}

private const val SEEK_STEP_MS = 10_000L
private const val TRANSPORT_ALPHA = 0.7f
private const val DISABLED_SURFACE_ALPHA = 0.35f
private const val DISABLED_CONTENT_ALPHA = 0.4f
private const val NAV_GAP_COUNT = 4
private const val SIDE_BUTTON_COUNT = 4
private val SIDE_BUTTON_SIZE = 48.dp
private val PLAY_BUTTON_SIZE = 72.dp
private val PLAY_ICON_SIZE = 36.dp
private val FIVE_BUTTONS_WIDTH = PLAY_BUTTON_SIZE + SIDE_BUTTON_SIZE * SIDE_BUTTON_COUNT
private val MIN_TRANSPORT_GAP = 0.dp
private val MAX_TRANSPORT_GAP = 24.dp
