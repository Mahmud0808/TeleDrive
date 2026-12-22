package com.drdisagree.teledrive.presentation.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.preview.player.TrackRow
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.player_track_unsupported
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackPickerSheet(
    title: String,
    tracks: List<PlayerTrack>,
    offLabel: String?,
    offSelected: Boolean,
    onSelectOff: () -> Unit,
    onSelect: (PlayerTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val unsupported = stringResource(Res.string.player_track_unsupported)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        FocusRingHost {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
            )

            if (offLabel != null) {
                TrackRow(
                    label = offLabel,
                    detail = null,
                    selected = offSelected,
                    onClick = onSelectOff
                )
            }

            tracks.forEach { track ->
                TrackRow(
                    label = track.label,
                    detail = if (track.supported) null else unsupported,
                    selected = track.selected,
                    onClick = { onSelect(track) }
                )
            }

            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(8.dp)
            )
        }
    }
}
