package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
internal fun RowIcon(icon: ImageVector?, tint: Color? = null) {
    icon ?: return

    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(ROW_ICON_SIZE)
    )
    Spacer(Modifier.width(16.dp))
}

private val ROW_ICON_SIZE = 24.dp
