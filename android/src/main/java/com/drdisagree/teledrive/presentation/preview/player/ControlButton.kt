package com.drdisagree.teledrive.presentation.preview.player

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.drdisagree.teledrive.presentation.components.IconTooltip

@Composable
internal fun ControlButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    active: Boolean = false,
    enabled: Boolean = true
) {
    IconTooltip(label = description) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (active) {
                    MaterialTheme.colorScheme.primary.copy(alpha = SURFACE_ALPHA)
                } else {
                    playerSurfaceColor().copy(alpha = SURFACE_ALPHA)
                },
                contentColor = playerContentColor()
            )
        ) {
            Icon(imageVector = icon, contentDescription = description)
        }
    }
}

private const val SURFACE_ALPHA = 0.35f
