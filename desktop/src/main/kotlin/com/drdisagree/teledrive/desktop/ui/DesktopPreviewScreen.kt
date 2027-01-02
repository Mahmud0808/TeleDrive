package com.drdisagree.teledrive.desktop.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.desktop.media.ExternalMediaPlayer
import com.drdisagree.teledrive.desktop.resources.Res as DesktopRes
import com.drdisagree.teledrive.desktop.resources.preview_open_failed
import com.drdisagree.teledrive.desktop.media.player.LocalPlayerKeys
import com.drdisagree.teledrive.desktop.media.player.PlayerKeys
import com.drdisagree.teledrive.desktop.ui.preview.PreviewOverflowMenu
import com.drdisagree.teledrive.desktop.ui.preview.PreviewPagerButton
import com.drdisagree.teledrive.desktop.ui.preview.PreviewPane
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.common.load
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.FileInfoSheet
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.RenameDialog
import com.drdisagree.teledrive.presentation.downloads.DownloadConflictDialog
import com.drdisagree.teledrive.presentation.platform.LocalImageClipboard
import com.drdisagree.teledrive.presentation.preview.PreviewFolderPicker
import com.drdisagree.teledrive.presentation.preview.PreviewViewModel
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_rename_file
import com.drdisagree.teledrive.resources.preview_confirm_trash_file_message
import com.drdisagree.teledrive.resources.preview_copy_image_failed
import com.drdisagree.teledrive.resources.preview_file_info
import com.drdisagree.teledrive.resources.preview_image_copied
import com.drdisagree.teledrive.resources.preview_move_to_trash
import com.drdisagree.teledrive.resources.preview_next
import com.drdisagree.teledrive.resources.preview_no_player_app
import com.drdisagree.teledrive.resources.preview_previous
import com.drdisagree.teledrive.resources.preview_stream_failed
import java.io.File
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Media never plays in the window; anything the shared resolver cannot render inline opens in the
 * system viewer.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DesktopPreviewScreen(
    onBack: () -> Unit,
    viewModel: PreviewViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val mediaQueue by viewModel.mediaQueue.collectAsState()
    val autoplayMedia by viewModel.autoplayMedia.collectAsState()
    LaunchedEffect(state.closed) { if (state.closed) onBack() }

    var currentId by remember(state.ready, state.windowGeneration) {
        mutableStateOf(state.files.getOrNull(state.initialIndex)?.id)
    }
    var lastIndex by remember(state.ready, state.windowGeneration) {
        mutableIntStateOf(state.initialIndex)
    }
    val index = state.files.indexOfFirst { it.id == currentId }
        .takeIf { it >= 0 }
        ?: lastIndex.coerceIn(0, (state.files.size - 1).coerceAtLeast(0))
    val pagedFile = state.files.getOrNull(index)

    SideEffect {
        lastIndex = index
        currentId = pagedFile?.id
    }

    LaunchedEffect(pagedFile?.id) { pagedFile?.let { viewModel.onPageShown(it.id) } }

    fun showPage(target: Int) {
        state.files.getOrNull(target)?.let { currentId = it.id }
    }

    val liveFile by remember(pagedFile?.id) {
        pagedFile?.let { viewModel.observeFile(it.id) } ?: flowOf(null)
    }.collectAsState(initial = pagedFile)
    val file = liveFile?.takeIf { it.id == pagedFile?.id } ?: pagedFile

    val fullscreenController = LocalFullscreenController.current
    val isVideo = file?.category == FileCategory.VIDEO

    LaunchedEffect(isVideo, state.ready, fullscreenController) {
        if (state.ready && !isVideo && fullscreenController?.isFullscreen() == true) {
            fullscreenController.toggle()
        }
    }

    DisposableEffect(fullscreenController) {
        onDispose {
            if (fullscreenController?.isFullscreen() == true) fullscreenController.toggle()
        }
    }

    val infoTarget by viewModel.infoTarget.collectAsState()
    var showOverflow by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DriveFile?>(null) }
    var moveTarget by remember { mutableStateOf<DriveFile?>(null) }
    var copyTarget by remember { mutableStateOf<DriveFile?>(null) }
    var trashTarget by remember { mutableStateOf<DriveFile?>(null) }
    var playerChromeVisible by remember { mutableStateOf(true) }
    val playerKeys = remember { PlayerKeys() }

    LaunchedEffect(file?.id) { playerChromeVisible = true }

    val snackbarHostState = remember { SnackbarHostState() }
    val playScope = rememberCoroutineScope()
    val imageClipboard = LocalImageClipboard.current

    fun showFileById(targetId: String) {
        playScope.launch {
            if (viewModel.preparePage(targetId) != null) currentId = targetId
        }
    }

    val copyImage: (String, String) -> Unit = { path, mimeType ->
        playScope.launch {
            val message = if (imageClipboard.copy(path, mimeType)) {
                Res.string.preview_image_copied
            } else {
                Res.string.preview_copy_image_failed
            }

            snackbarHostState.showSnackbar(getString(message))
        }
    }

    val externalPlayer = koinInject<ExternalMediaPlayer>()
    val streamFailedMessage = stringResource(Res.string.preview_stream_failed)
    val noPlayerMessage = stringResource(Res.string.preview_no_player_app)

    val playInAnotherApp: (DriveFile) -> Unit = { target ->
        playScope.launch {
            val local = target.localPath?.takeIf { File(it).isFile }
            val message = when {
                local != null -> noPlayerMessage.takeUnless { openExternally(local) }
                else -> {
                    val url = viewModel.externalStreamUrl(target)

                    when {
                        url == null -> streamFailedMessage
                        !externalPlayer.play(url) -> noPlayerMessage
                        else -> null
                    }
                }
            }

            message?.let { snackbarHostState.showSnackbar(it) }
        }
    }

    val openFailedMessage = stringResource(DesktopRes.string.preview_open_failed)
    val openWithSystemApp: (String) -> Unit = { path ->
        if (!openExternally(path)) playScope.launch { snackbarHostState.showSnackbar(openFailedMessage) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.load()) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val focusRequester = remember { FocusRequester() }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

        LaunchedEffect(state.ready) { if (state.ready) focusRequester.requestFocus() }

        @Composable
        fun PreviewTopBar() {
            TopAppBar(
                title = {
                    Text(
                        text = file?.name.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconTooltip(label = stringResource(Res.string.common_back)) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.common_back)
                            )
                        }
                    }
                },
                actions = {
                    file?.let { currentFile ->
                        IconTooltip(label = stringResource(Res.string.preview_file_info)) {
                            IconButton(onClick = { viewModel.showInfo(currentFile) }) {
                                Icon(
                                    Icons.Filled.Info,
                                    contentDescription = stringResource(Res.string.preview_file_info)
                                )
                            }
                        }

                        Box {
                            IconTooltip(label = stringResource(Res.string.common_actions)) {
                                IconButton(onClick = { showOverflow = true }) {
                                    Icon(
                                        Icons.Filled.MoreVert,
                                        contentDescription = stringResource(Res.string.common_actions)
                                    )
                                }
                            }

                            PreviewOverflowMenu(
                                expanded = showOverflow,
                                file = currentFile,
                                viewModel = viewModel,
                                onDismiss = { showOverflow = false },
                                onRename = { renameTarget = it },
                                onMove = { moveTarget = it },
                                onCopy = { copyTarget = it },
                                onTrash = { trashTarget = it },
                                onPlayInAnotherApp = playInAnotherApp,
                                onOpenExternally = openWithSystemApp,
                                onCopyImage = copyImage
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (playerKeys.handler?.invoke(event) == true) return@onPreviewKeyEvent true

                    when (event.key) {
                        Key.DirectionLeft, Key.DirectionRight, Key.PageUp, Key.PageDown -> {
                            val next = when (event.key) {
                                Key.PageDown -> true
                                Key.PageUp -> false
                                else -> (event.key == Key.DirectionRight) != rtl
                            }

                            if (next && index < state.files.lastIndex) showPage(index + 1)
                            if (!next && index > 0) showPage(index - 1)
                            true
                        }

                        Key.Escape -> {
                            onBack()
                            true
                        }

                        else -> false
                    }
                }
        ) {
            when {
                !state.ready || file == null -> LoadingState()
                else -> AnimatedContent(
                    targetState = index to file,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val forward = targetState.first >= initialState.first
                        val enter = slideInHorizontally { width ->
                            if (forward != rtl) width else -width
                        } + fadeIn()
                        val exit = slideOutHorizontally { width ->
                            if (forward != rtl) -width else width
                        } + fadeOut()

                        enter togetherWith exit
                    },
                    contentKey = { it.second.id }
                ) { (_, pageFile) ->
                    val pagePrevId = mediaQueue.previousId(pageFile.id)
                    val pageNextId = mediaQueue.nextId(pageFile.id)

                    CompositionLocalProvider(LocalPlayerKeys provides playerKeys) {
                        PreviewPane(
                            viewModel = viewModel,
                            file = pageFile,
                            snackbarHostState = snackbarHostState,
                            autoplay = autoplayMedia,
                            showMediaNavigation = mediaQueue.hasMultiple,
                            hasPreviousMedia = pagePrevId != null,
                            hasNextMedia = pageNextId != null,
                            onPreviousMedia = { pagePrevId?.let(::showFileById) },
                            onNextMedia = { pageNextId?.let(::showFileById) },
                            onPlayerControlsVisibilityChange = { playerChromeVisible = it },
                            onImageClick = { playerChromeVisible = !playerChromeVisible }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = playerChromeVisible || showOverflow,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                PreviewTopBar()
            }

            if (state.files.size > 1 && playerChromeVisible) {
                PreviewPagerButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(Res.string.preview_previous),
                    enabled = index > 0,
                    onClick = { showPage(index - 1) },
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp)
                )

                PreviewPagerButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(Res.string.preview_next),
                    enabled = index < state.files.lastIndex,
                    onClick = { showPage(index + 1) },
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp)
                )
            }
        }
    }

    DownloadConflictDialog(viewModel.downloadPrompt)

    renameTarget?.let { target ->
        RenameDialog(
            title = stringResource(Res.string.common_rename_file),
            initialValue = target.name,
            confirmLabel = stringResource(Res.string.common_rename),
            onConfirm = {
                viewModel.rename(target, it)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }

    moveTarget?.let { target ->
        PreviewFolderPicker(
            file = target,
            moving = true,
            viewModel = viewModel,
            onDismiss = { moveTarget = null }
        )
    }

    copyTarget?.let { target ->
        PreviewFolderPicker(
            file = target,
            moving = false,
            viewModel = viewModel,
            onDismiss = { copyTarget = null }
        )
    }

    trashTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(Res.string.preview_move_to_trash),
            message = stringResource(Res.string.preview_confirm_trash_file_message, target.name),
            confirmLabel = stringResource(Res.string.common_move_trash),
            destructive = true,
            onConfirm = {
                viewModel.moveToTrash(target)
                trashTarget = null
            },
            onDismiss = { trashTarget = null }
        )
    }

    infoTarget?.let { info ->
        FileInfoSheet(
            file = info.file,
            onDismiss = viewModel::dismissInfo,
            folderPath = info.folderPath
        )
    }
}
