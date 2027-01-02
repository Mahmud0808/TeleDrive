package com.drdisagree.teledrive.presentation.files

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import com.drdisagree.teledrive.presentation.components.ActionMenu
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.thenRun
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_clear_selection
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FolderMenuBar(
    name: String,
    lifted: Boolean,
    actions: List<MenuAction>,
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    TopAppBar(
        colors = liftedTopAppBarColors(lifted),
        title = {
            GlassToolbarTitle {
                Text(text = name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = {
            GlassToolbarItem {
                IconTooltip(label = stringResource(Res.string.common_clear_selection)) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(Res.string.common_clear_selection)
                        )
                    }
                }
            }
        },
        actions = {
            GlassToolbarItem {
                Box {
                    IconTooltip(label = stringResource(Res.string.common_actions)) {
                        IconButton(onClick = { expanded = true }) {
                            Icon(
                                Icons.Filled.MoreVert,
                                contentDescription = stringResource(Res.string.common_actions)
                            )
                        }
                    }

                    ActionMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        actions = actions.map { it.thenRun(onDismiss) }
                    )
                }
            }
        }
    )
}
