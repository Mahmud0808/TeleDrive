package com.drdisagree.teledrive.presentation.channels

import com.drdisagree.teledrive.presentation.components.glass.GlassSnackbarHost
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.common.resolve
import com.drdisagree.teledrive.presentation.components.BlockingProgressDialog
import com.drdisagree.teledrive.presentation.components.CollectionShortcuts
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
import com.drdisagree.teledrive.presentation.platform.LocalImagePicker
import com.drdisagree.teledrive.presentation.platform.PickResult
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_create_one_teledrive_store
import com.drdisagree.teledrive.resources.channels_creates_private_channel_account
import com.drdisagree.teledrive.resources.channels_look_drives
import com.drdisagree.teledrive.resources.channels_new_drive
import com.drdisagree.teledrive.resources.channels_no_drives_yet
import com.drdisagree.teledrive.resources.channels_rename_drive
import com.drdisagree.teledrive.resources.channels_renames_channel_telegram_well
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_create
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_storage_channels
import com.drdisagree.teledrive.resources.error_image_unreadable
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import com.drdisagree.teledrive.presentation.channels.components.ChannelRow
import com.drdisagree.teledrive.presentation.channels.components.DeleteChannelDialog
import com.drdisagree.teledrive.presentation.channels.components.ChannelNameDialog
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Refresh
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.resources.channels_leave_drive
import com.drdisagree.teledrive.resources.channels_leave_message
import com.drdisagree.teledrive.resources.channels_leave_title

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChannelsScreen(
    onBack: () -> Unit,
    onShareDrive: (Long) -> Unit,
    viewModel: ChannelsViewModel = koinViewModel()
) {
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val working by viewModel.working.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DriveChannel?>(null) }
    var deleteTarget by remember { mutableStateOf<DriveChannel?>(null) }
    var pictureTarget by remember { mutableStateOf<DriveChannel?>(null) }
    val imagePicker = LocalImagePicker.current

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    working?.let { BlockingProgressDialog(message = it.resolve()) }

    if (showCreate) {
        ChannelNameDialog(
            title = stringResource(Res.string.channels_new_drive),
            description = stringResource(Res.string.channels_creates_private_channel_account),
            confirmLabel = stringResource(Res.string.common_create),
            onConfirm = { label ->
                showCreate = false
                viewModel.create(label)
            },
            onDismiss = { showCreate = false }
        )
    }

    renameTarget?.let { channel ->
        ChannelNameDialog(
            title = stringResource(Res.string.channels_rename_drive),
            description = stringResource(Res.string.channels_renames_channel_telegram_well),
            confirmLabel = stringResource(Res.string.common_rename),
            initialValue = channel.label,
            onConfirm = { label ->
                renameTarget = null
                viewModel.rename(channel.chatId, label)
            },
            onDismiss = { renameTarget = null }
        )
    }

    pictureTarget?.let { channel ->
        DrivePictureDialog(
            hasPicture = channel.photoPath != null,
            onPreset = { pixels, size ->
                pictureTarget = null
                viewModel.setPresetPicture(channel.chatId, pixels, size)
            },
            onChooseImage = {
                pictureTarget = null
                imagePicker.pick { result ->
                    when (result) {
                        is PickResult.Picked -> viewModel.setPicture(channel.chatId, result.path)
                        is PickResult.Unreadable -> viewModel.notify(
                            UiText.Resource(Res.string.error_image_unreadable)
                        )
                        is PickResult.Canceled -> Unit
                    }
                }
            },
            onRemove = {
                pictureTarget = null
                viewModel.removePicture(channel.chatId)
            },
            onDismiss = { pictureTarget = null }
        )
    }

    deleteTarget?.takeUnless { it.owned }?.let { channel ->
        ConfirmDialog(
            title = stringResource(Res.string.channels_leave_title, channel.displayName),
            message = stringResource(Res.string.channels_leave_message),
            confirmLabel = stringResource(Res.string.channels_leave_drive),
            destructive = true,
            onConfirm = {
                deleteTarget = null
                viewModel.remove(channel)
            },
            onDismiss = { deleteTarget = null }
        )
    }

    deleteTarget?.takeIf { it.owned }?.let { channel ->
        DeleteChannelDialog(
            channel = channel,
            onConfirm = {
                deleteTarget = null
                viewModel.remove(channel)
            },
            onDismiss = { deleteTarget = null }
        )
    }

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        snackbarHost = { GlassSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(Res.string.common_storage_channels)) }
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
                },
                actions = {
                    GlassToolbarItem {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTooltip(label = stringResource(Res.string.channels_look_drives)) {
                                IconButton(onClick = viewModel::refresh) {
                                    Icon(
                                        Icons.Filled.Refresh,
                                        contentDescription = stringResource(Res.string.channels_look_drives)
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = stringResource(Res.string.channels_new_drive)
                    )
                },
                text = { Text(stringResource(Res.string.channels_new_drive)) }
            )
        }
    ) { padding ->
        if (channels.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.CloudQueue,
                title = stringResource(Res.string.channels_no_drives_yet),
                description = stringResource(Res.string.channels_create_one_teledrive_store),
                modifier = Modifier.padding(padding)
            )
            return@GlassScaffold
        }

        val keyboard = rememberKeyboardCollection(listState)
        val shortcuts = CollectionShortcuts(
            onDelete = { index ->
                if (channels.size > 1) channels.getOrNull(index)?.let { deleteTarget = it }
            },
            onRename = { index ->
                channels.getOrNull(index)?.takeIf { it.owned }?.let { renameTarget = it }
            },
            onBack = onBack
        )

        Box {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .keyboardCollection(keyboard, channels.size, shortcuts),
                contentPadding = padding.add(horizontal = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(channels, key = { _, it -> it.chatId }) { index, channel ->
                    ChannelRow(
                        channel = channel,
                        onOpen = { viewModel.switchTo(channel.chatId) },
                        onShare = { onShareDrive(channel.chatId) },
                        onRename = { renameTarget = channel },
                        onChangePicture = { pictureTarget = channel },
                        onDelete = { deleteTarget = channel },
                        onBackupPaused = { paused ->
                            viewModel.setBackupPaused(channel.chatId, paused)
                        },
                        canDelete = channels.size > 1,
                        actionsFocusable = keyboard.current == index,
                        modifier = Modifier
                            .keyboardCollectionItem(keyboard, index)
                            .animateItem(
                            fadeInSpec = tween(ROW_FADE_MS),
                            fadeOutSpec = tween(ROW_FADE_MS),
                            placementSpec = spring(
                                stiffness = Spring.StiffnessMediumLow,
                                visibilityThreshold = IntOffset.VisibilityThreshold
                            )
                        )
                    )
                }
            }

            VerticalScrollbar(
                listState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }
}

private const val ROW_FADE_MS = 180
