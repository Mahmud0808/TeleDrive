package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.focusable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.domain.model.Exclusion
import com.drdisagree.teledrive.domain.model.ExclusionType
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.components.CollectionShortcuts
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.keyboardCollection
import com.drdisagree.teledrive.presentation.components.keyboardCollectionItem
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberKeyboardCollection
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.settings.dialogs.AddExclusionDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.exclusions_dot_names
import com.drdisagree.teledrive.resources.settings_add_exclusion
import com.drdisagree.teledrive.resources.settings_excluded_files_folders_skipped
import com.drdisagree.teledrive.resources.settings_exclusion_remove_message
import com.drdisagree.teledrive.resources.settings_exclusions
import com.drdisagree.teledrive.resources.settings_no_exclusions
import com.drdisagree.teledrive.resources.settings_remove
import com.drdisagree.teledrive.resources.settings_remove_exclusion
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExclusionsScreen(
    onBack: () -> Unit,
    viewModel: ExclusionsViewModel = koinViewModel()
) {
    val exclusions by viewModel.exclusions.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var exclusionToRemove by remember { mutableStateOf<Exclusion?>(null) }

    exclusionToRemove?.let { exclusion ->
        ConfirmDialog(
            title = stringResource(Res.string.settings_remove_exclusion),
            message = stringResource(Res.string.settings_exclusion_remove_message, exclusion.value),
            confirmLabel = stringResource(Res.string.settings_remove),
            destructive = true,
            onConfirm = {
                exclusionToRemove = null
                viewModel.remove(exclusion.id)
            },
            onDismiss = { exclusionToRemove = null }
        )
    }

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(Res.string.settings_exclusions)) }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconTooltip(label = stringResource(Res.string.common_back)) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(Res.string.common_back)
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            IconTooltip(label = stringResource(Res.string.settings_add_exclusion)) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = stringResource(Res.string.settings_add_exclusion)
                    )
                }
            }
        }
    ) { padding ->
        if (exclusions.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Block,
                title = stringResource(Res.string.settings_no_exclusions),
                description = stringResource(Res.string.settings_excluded_files_folders_skipped),
                modifier = Modifier.padding(padding)
            )
            return@GlassScaffold
        }
        val keyboard = rememberKeyboardCollection(listState)
        val shortcuts = CollectionShortcuts(
            onToggleSelect = { index ->
                exclusions.getOrNull(index)?.let { viewModel.setEnabled(it.id, !it.enabled) }
            },
            onDelete = { index -> exclusions.getOrNull(index)?.let { exclusionToRemove = it } },
            onBack = onBack
        )
        Box {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .keyboardCollection(keyboard, exclusions.size, shortcuts),
                contentPadding = padding.add(top = 8.dp, bottom = 96.dp)
            ) {
                itemsIndexed(exclusions, key = { _, it -> it.id }) { index, exclusion ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val actions = Modifier.focusProperties { canFocus = keyboard.current == index }
                    Row(
                        modifier = Modifier
                            .keyboardCollectionItem(keyboard, index)
                            .animateItem()
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {}
                            .indication(interactionSource, ripple())
                            .focusable(interactionSource = interactionSource)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayValue(exclusion),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = labelFor(exclusion.type),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val exclusionLabel = displayValue(exclusion)
                        Switch(
                            checked = exclusion.enabled,
                            onCheckedChange = { viewModel.setEnabled(exclusion.id, it) },
                            modifier = actions.semantics { contentDescription = exclusionLabel }
                        )
                        IconTooltip(label = stringResource(Res.string.settings_remove)) {
                            IconButton(onClick = { exclusionToRemove = exclusion }, modifier = actions) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = stringResource(Res.string.settings_remove)
                                )
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(listState, PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()))
        }
    }

    if (showAddDialog) {
        AddExclusionDialog(
            onAdd = { type, value ->
                viewModel.add(type, value)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun displayValue(exclusion: Exclusion): String = when (exclusion.type) {
    ExclusionType.HIDDEN -> stringResource(Res.string.exclusions_dot_names)
    ExclusionType.MAX_SIZE -> exclusion.value.toLongOrNull()?.let(Formatters::bytes) ?: exclusion.value
    else -> exclusion.value
}
