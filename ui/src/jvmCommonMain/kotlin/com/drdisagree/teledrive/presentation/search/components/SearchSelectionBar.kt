package com.drdisagree.teledrive.presentation.search.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.drdisagree.teledrive.presentation.components.ActionMenu
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LocalCanEdit
import com.drdisagree.teledrive.presentation.components.MenuAction
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.search.SearchUiState
import com.drdisagree.teledrive.presentation.search.SearchViewModel
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_clear
import com.drdisagree.teledrive.resources.common_select_all
import com.drdisagree.teledrive.resources.files_move
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchSelectionBar(
    state: SearchUiState,
    lifted: Boolean,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    viewModel: SearchViewModel,
    actions: List<MenuAction>,
    onMove: () -> Unit
) {
    TopAppBar(
        colors = liftedTopAppBarColors(lifted),
        title = {
            GlassToolbarTitle { Text(state.selectionCount.toString()) }
        },
        navigationIcon = {
            GlassToolbarItem {
                IconTooltip(label = stringResource(Res.string.common_clear)) {
                    IconButton(onClick = viewModel::clearSelection) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(Res.string.common_clear)
                        )
                    }
                }
            }
        },
        actions = {
            GlassToolbarItem {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTooltip(label = stringResource(Res.string.common_select_all)) {
                        IconButton(onClick = viewModel::selectAll) {
                            Icon(
                                Icons.Filled.SelectAll,
                                contentDescription = stringResource(Res.string.common_select_all)
                            )
                        }
                    }

                    if (LocalCanEdit.current) {
                        IconTooltip(label = stringResource(Res.string.files_move)) {
                            IconButton(onClick = onMove) {
                                Icon(
                                    Icons.AutoMirrored.Filled.DriveFileMove,
                                    contentDescription = stringResource(Res.string.files_move)
                                )
                            }
                        }
                    }

                    Box {
                        IconTooltip(label = stringResource(Res.string.common_actions)) {
                            IconButton(onClick = { onMenuExpandedChange(true) }) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = stringResource(Res.string.common_actions)
                                )
                            }
                        }

                        ActionMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { onMenuExpandedChange(false) },
                            actions = actions
                        )
                    }
                }
            }
        }
    )
}
