package com.drdisagree.teledrive.presentation.proxy.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.ProxyServer
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import com.drdisagree.teledrive.presentation.proxy.ProxyReachability
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.proxy_delete_action
import com.drdisagree.teledrive.resources.proxy_edit
import com.drdisagree.teledrive.resources.proxy_endpoint
import com.drdisagree.teledrive.resources.proxy_test
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProxyCard(
    proxy: ProxyServer,
    routing: Boolean,
    reachability: ProxyReachability?,
    actionsFocusable: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val inUse = proxy.isActive && routing

    val container by animateColorAsState(
        targetValue = if (inUse) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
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
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(shape)
            .selectable(selected = proxy.isActive, role = Role.RadioButton, onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = proxy.isActive, onClick = null)
            Spacer(Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = proxy.label.ifBlank { proxy.host },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = stringResource(
                        Res.string.proxy_endpoint,
                        typeLabel(proxy.type),
                        proxy.host,
                        proxy.port
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                AnimatedContent(
                    targetState = reachability,
                    label = REACHABILITY_LABEL
                ) { state ->
                    if (state == null) Box(Modifier.fillMaxWidth()) else ReachabilityLine(state)
                }
            }

            Spacer(Modifier.width(8.dp))
            Box {
                IconTooltip(label = stringResource(Res.string.common_actions)) {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.focusProperties { canFocus = actionsFocusable }
                    ) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = stringResource(Res.string.common_actions)
                        )
                    }
                }

                GlassDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    FocusRingHost {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.proxy_test)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.NetworkCheck,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onTest()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.proxy_edit)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.proxy_delete_action)) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

private const val REACHABILITY_LABEL = "reachability"
