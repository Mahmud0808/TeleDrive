package com.drdisagree.teledrive.presentation.proxy.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.proxy_route_needs_one
import com.drdisagree.teledrive.resources.proxy_route_off_summary
import com.drdisagree.teledrive.resources.proxy_route_on_summary
import com.drdisagree.teledrive.resources.proxy_route_through
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RoutingCard(
    enabled: Boolean,
    hasProxies: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val container by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = ColorSpec,
        label = COLOR_LABEL
    )

    val onContainer by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ColorSpec,
        label = COLOR_LABEL
    )

    val onContainerVariant by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ColorSpec,
        label = COLOR_LABEL
    )

    val shape = MaterialTheme.shapes.extraLarge

    Surface(
        shape = shape,
        color = container,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onChange)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.proxy_route_through),
                    style = MaterialTheme.typography.titleMedium,
                    color = onContainer
                )

                Spacer(Modifier.height(4.dp))

                val summary = when {
                    !hasProxies -> Res.string.proxy_route_needs_one
                    enabled -> Res.string.proxy_route_on_summary
                    else -> Res.string.proxy_route_off_summary
                }

                AnimatedContent(targetState = summary, label = SUMMARY_LABEL) { line ->
                    Text(
                        text = stringResource(line),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainerVariant
                    )
                }
            }

            Spacer(Modifier.width(16.dp))
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

private const val SUMMARY_LABEL = "summary"
