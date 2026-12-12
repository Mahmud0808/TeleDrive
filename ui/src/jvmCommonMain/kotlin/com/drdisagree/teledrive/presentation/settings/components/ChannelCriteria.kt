package com.drdisagree.teledrive.presentation.settings.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.settings_shown_channels_private_owned
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ChannelCriteria() {
    Text(
        text = stringResource(Res.string.settings_shown_channels_private_owned),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
