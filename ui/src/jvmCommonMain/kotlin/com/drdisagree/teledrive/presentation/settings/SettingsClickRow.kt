package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
fun SettingsClickRow(
    title: String,
    onClick: (() -> Unit)?,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    titleColor: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    match: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .settingsSearchTarget(title)
            .clickable(enabled = enabled && onClick != null, role = Role.Button) {
                onClick?.invoke()
            }
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = SettingsRowHorizontalPadding, vertical = SettingsRowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIcon(icon, titleColor)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                highlightMatch(title, match, MaterialTheme.colorScheme.primary),
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor ?: MaterialTheme.colorScheme.onSurface
            )

            if (subtitleContent != null) {
                subtitleContent()
            } else {
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        trailing?.let {
            Spacer(Modifier.width(16.dp))
            it()
        }
    }
}
