package com.drdisagree.teledrive.presentation.files.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.files.Marker
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_backed_up
import com.drdisagree.teledrive.resources.common_backup_not_backed_up
import com.drdisagree.teledrive.resources.common_backup_queued
import com.drdisagree.teledrive.resources.common_backup_uploading
import com.drdisagree.teledrive.resources.common_upload
import com.drdisagree.teledrive.resources.settings_exclusions
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun QuickBadge(marker: Marker, count: Int, modifier: Modifier, enabled: Boolean, upload: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val (icon, tint, label) = when (marker) {
        Marker.DONE -> Triple(Icons.Filled.CloudDone, if (dark) Color(0xFF51D68B) else Color(0xFF15753A), Res.string.app_backed_up)
        Marker.EXCLUDED -> Triple(Icons.Filled.CloudOff, if (dark) Color(0xFFFFD740) else Color(0xFF976800), Res.string.settings_exclusions)
        Marker.PENDING -> Triple(Icons.Filled.CloudOff, colors.error, Res.string.common_backup_not_backed_up)
        Marker.ACTIVE -> Triple(Icons.Filled.CloudUpload, colors.primary, Res.string.common_backup_uploading)
        Marker.QUEUED -> Triple(Icons.Filled.CloudQueue, colors.onSurfaceVariant, Res.string.common_backup_queued)
    }
    val action = if (enabled && marker == Marker.PENDING) {
        Modifier.clickable(onClickLabel = stringResource(Res.string.common_upload), onClick = upload)
    } else Modifier
    Row(
        modifier.then(action).sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, stringResource(label), Modifier.size(18.dp), tint = tint)
        if (count > 0) Text(count.toString(), color = tint, style = MaterialTheme.typography.labelSmall)
    }
}
