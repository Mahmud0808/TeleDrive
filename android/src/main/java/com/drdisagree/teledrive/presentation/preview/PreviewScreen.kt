package com.drdisagree.teledrive.presentation.preview

import com.drdisagree.teledrive.presentation.components.glass.rememberGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.glassSource
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassMenuBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.PipController
import com.drdisagree.teledrive.core.media.StreamingService
import com.drdisagree.teledrive.core.media.TelegramDataSourceFactory
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.openWith
import com.drdisagree.teledrive.presentation.preview.document.DocumentFormat
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.FileInfoSheet
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.RenameDialog
import com.drdisagree.teledrive.presentation.platform.LocalImageClipboard
import com.drdisagree.teledrive.presentation.platform.rememberIsTv
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.common_free_space
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_rename_file
import com.drdisagree.teledrive.resources.common_upload
import com.drdisagree.teledrive.resources.files_hide
import com.drdisagree.teledrive.resources.files_unhide
import com.drdisagree.teledrive.resources.note_edit_action
import com.drdisagree.teledrive.resources.preview_add_favorites
import com.drdisagree.teledrive.resources.preview_archive
import com.drdisagree.teledrive.resources.preview_confirm_trash_file_message
import com.drdisagree.teledrive.resources.preview_file_info
import com.drdisagree.teledrive.resources.preview_move_to_trash
import com.drdisagree.teledrive.resources.preview_no_player_app
import com.drdisagree.teledrive.resources.preview_play_in_another_app
import com.drdisagree.teledrive.resources.preview_remove_favorites
import com.drdisagree.teledrive.resources.preview_share_chooser_title
import com.drdisagree.teledrive.resources.preview_copy_image
import com.drdisagree.teledrive.resources.preview_copy_image_failed
import com.drdisagree.teledrive.resources.preview_image_copied
import com.drdisagree.teledrive.resources.preview_open_with
import com.drdisagree.teledrive.resources.preview_share_copy
import com.drdisagree.teledrive.resources.preview_stream_failed
import com.drdisagree.teledrive.resources.preview_unarchive
import java.io.File
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import com.drdisagree.teledrive.presentation.preview.page.PreviewPage

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    onBack: () -> Unit,
    onEditNote: (String, String) -> Unit,
    viewModel: PreviewViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val infoTarget by viewModel.infoTarget.collectAsStateWithLifecycle()
    val backgroundPlayback by viewModel.backgroundPlayback.collectAsStateWithLifecycle()
    val preferredAudioLanguage by viewModel.preferredAudioLanguage.collectAsStateWithLifecycle()
    val preferredSubtitleLanguage by
    viewModel.preferredSubtitleLanguage.collectAsStateWithLifecycle()
    val storedTextScale by viewModel.textScale.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val playScope = rememberCoroutineScope()
    val noPlayerMessage = stringResource(Res.string.preview_no_player_app)
    val imageClipboard = LocalImageClipboard.current
    val imageCopiedMessage = stringResource(Res.string.preview_image_copied)
    val copyFailedMessage = stringResource(Res.string.preview_copy_image_failed)
    val streamFailedMessage = stringResource(Res.string.preview_stream_failed)
    val shareChooserTitle = stringResource(Res.string.preview_share_chooser_title)
    val openWithTitle = stringResource(Res.string.preview_open_with)
    val dataSourceFactory = koinInject<TelegramDataSourceFactory>()

    var renameTarget by remember { mutableStateOf<DriveFile?>(null) }
    var deleteTarget by remember { mutableStateOf<DriveFile?>(null) }
    var showOverflow by remember { mutableStateOf(false) }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.retryLocalCopyRemoval()
    }

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    LaunchedEffect(Unit) {
        viewModel.deleteConsentRequests.collect { request ->
            deleteConsentLauncher.launch(IntentSenderRequest.Builder(request).build())
        }
    }

    LaunchedEffect(state.closed) {
        if (state.closed) onBack()
    }

    if (!state.ready) {
        LoadingState()
        return
    }

    if (state.files.isEmpty()) {
        onBack()
        return
    }

    val pagerState = rememberPagerState(
        initialPage = state.initialIndex.coerceAtMost(state.files.lastIndex),
        pageCount = { state.files.size }
    )
    val pagedFile = state.files[pagerState.currentPage.coerceAtMost(state.files.lastIndex)]

    LaunchedEffect(pagedFile.id) { viewModel.onPageShown(pagedFile.id) }

    // The pager holds a snapshot, so the open row is read live and edits made elsewhere show at
    // once.
    val liveFile by remember(pagedFile.id) { viewModel.observeFile(pagedFile.id) }
        .collectAsStateWithLifecycle(initialValue = pagedFile)
    val currentFile = liveFile ?: pagedFile

    val immersive = currentFile.category == FileCategory.IMAGE ||
            currentFile.category == FileCategory.VIDEO ||
            MimeTypes.isPdf(currentFile.mimeType) ||
            DocumentFormat.of(currentFile.name) == DocumentFormat.EPUB

    var chromeVisible by remember { mutableStateOf(true) }
    val playerSession = remember { PlayerSession() }
    val inPipMode by koinInject<PipController>().inPipMode.collectAsStateWithLifecycle()
    val chromeShown = (chromeVisible || !immersive) && !inPipMode

    val view = LocalView.current
    val activity = LocalActivity.current

    LaunchedEffect(chromeShown, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowInsetsControllerCompat(window, view)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        if (chromeShown) controller.show(WindowInsetsCompat.Type.systemBars())
        else controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    DisposableEffect(activity) {
        onDispose {
            val window = activity?.window ?: return@onDispose
            WindowInsetsControllerCompat(window, view)
                .show(WindowInsetsCompat.Type.systemBars())

            if (activity?.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }

            if (window.attributes.screenBrightness >= 0f) {
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }

    val tv = rememberIsTv()
    val stageFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val pageScope = rememberCoroutineScope()
    var stageFocused by remember { mutableStateOf(false) }
    var focusTopBarOnShow by remember { mutableStateOf(false) }

    LaunchedEffect(tv) {
        if (tv) runCatching { stageFocus.requestFocus() }
    }

    LaunchedEffect(chromeShown, focusTopBarOnShow) {
        if (!chromeShown || !focusTopBarOnShow) return@LaunchedEffect

        focusTopBarOnShow = false
        withFrameNanos { }
        runCatching { backFocus.requestFocus() }
    }

    val previewBackdrop = if (LocalLiquidGlass.current) rememberGlassBackdrop() else null

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .glassSource(previewBackdrop)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .focusRequester(stageFocus)
                    .onFocusChanged { stageFocused = it.isFocused }
                    .onKeyEvent { event ->
                        if (!stageFocused || event.type != KeyEventType.KeyDown) {
                            return@onKeyEvent false
                        }

                        val keyCode = event.nativeKeyEvent.keyCode
                        val target = when (keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> pagerState.currentPage - 1
                            KeyEvent.KEYCODE_DPAD_RIGHT -> pagerState.currentPage + 1
                            else -> null
                        }

                        when {
                            target != null -> {
                                if (target in state.files.indices) {
                                    pageScope.launch { pagerState.animateScrollToPage(target) }
                                }

                                true
                            }

                            keyCode == KeyEvent.KEYCODE_DPAD_UP -> {
                                chromeVisible = true
                                focusTopBarOnShow = true
                                true
                            }

                            RemoteKeys.isSelect(keyCode) -> {
                                chromeVisible = !chromeVisible
                                true
                            }

                            else -> false
                        }
                    }
                    .focusable(),
                key = { state.files[it].id }
            ) { page ->
                val file = state.files[page]
                val content by viewModel.contentFor(file).collectAsStateWithLifecycle()

                PreviewPage(
                    loadLinkMetadata = { url -> if (file.isEncrypted) null else viewModel.linkPreview(url) },
                    storedTextScale = storedTextScale,
                    onTextScaleChange = viewModel::setTextScale,
                    file = file,
                    content = content,
                    isActivePage = pagerState.currentPage == page,
                    dataSourceFactory = dataSourceFactory,
                    onDownload = { viewModel.download(file) },
                    chromeVisible = chromeVisible,
                    chromeHeld = showOverflow,
                    allowBackgroundPlayback = backgroundPlayback,
                    preferredAudioLanguage = preferredAudioLanguage,
                    preferredSubtitleLanguage = preferredSubtitleLanguage,
                    onPreferredAudioLanguage = viewModel::setPreferredAudioLanguage,
                    onPreferredSubtitleLanguage = viewModel::setPreferredSubtitleLanguage,
                    onToggleChrome = { chromeVisible = !chromeVisible },
                    onChromeRequested = { visible -> chromeVisible = visible },
                    resumePosition = { viewModel.resumePosition(file.id) },
                    onSavePosition = { position, duration ->
                        viewModel.savePosition(file.id, position, duration)
                    },
                    playerSession = playerSession
                )
            }

            AnimatedVisibility(
                visible = chromeShown,
                enter = slideInVertically { height -> -height } + fadeIn(),
                exit = slideOutVertically { height -> -height } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onPreviewKeyEvent { event ->
                        val down = event.type == KeyEventType.KeyDown &&
                                event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                        if (!down || focusManager.moveFocus(FocusDirection.Down)) {
                            return@onPreviewKeyEvent down
                        }

                        runCatching { stageFocus.requestFocus() }
                        true
                    }
            ) {
                CompositionLocalProvider(
                    LocalGlassBackdrop provides previewBackdrop,
                    LocalGlassMenuBackdrop provides previewBackdrop
                ) {
                    TopAppBar(
                        title = {
                            GlassToolbarTitle {
                                Text(
                                    currentFile.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        },
                        navigationIcon = {
                            GlassToolbarItem {
                                IconTooltip(label = stringResource(Res.string.common_back)) {
                                    IconButton(
                                        onClick = onBack,
                                        modifier = Modifier.focusRequester(backFocus)
                                    ) {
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
                                    if (MimeTypes.isText(currentFile.mimeType)) {
                                        IconTooltip(label = stringResource(Res.string.note_edit_action)) {
                                            IconButton(
                                                onClick = {
                                                    onEditNote(
                                                        currentFile.id,
                                                        currentFile.name.substringBeforeLast('.')
                                                    )
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Filled.Edit,
                                                    contentDescription = stringResource(Res.string.note_edit_action)
                                                )
                                            }
                                        }
                                    }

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

                                        GlassDropdownMenu(
                                            expanded = showOverflow,
                                            onDismissRequest = { showOverflow = false }
                                        ) {
                                            FocusRingHost {
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(
                                                                if (currentFile.isFavorite) {
                                                                    Res.string.preview_remove_favorites
                                                                } else {
                                                                    Res.string.preview_add_favorites
                                                                }
                                                            )
                                                        )
                                                    },
                                                    onClick = {
                                                        showOverflow = false
                                                        viewModel.setFavorite(
                                                            currentFile,
                                                            !currentFile.isFavorite
                                                        )
                                                    }
                                                )

                                                if (currentFile.category == FileCategory.VIDEO ||
                                                    currentFile.category == FileCategory.AUDIO
                                                ) {
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(stringResource(Res.string.preview_play_in_another_app))
                                                        },
                                                        onClick = {
                                                            showOverflow = false
                                                            val target = currentFile
                                                            playScope.launch {
                                                                val failure = playInAnotherApp(
                                                                    context,
                                                                    target,
                                                                    viewModel
                                                                )

                                                                when (failure) {
                                                                    PlayFailure.NO_APP -> noPlayerMessage
                                                                    PlayFailure.NO_STREAM -> streamFailedMessage
                                                                    null -> null
                                                                }?.let { message ->
                                                                    Toast
                                                                        .makeText(context, message, Toast.LENGTH_SHORT)
                                                                        .show()
                                                                }
                                                            }
                                                        }
                                                    )
                                                }

                                                val imagePath = viewModel.copyableImagePath(currentFile)
                                                if (imagePath != null) {
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(Res.string.preview_copy_image)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            val mimeType = currentFile.mimeType
                                                            playScope.launch {
                                                                val copied = imageClipboard.copy(imagePath, mimeType)
                                                                val message = when {
                                                                    !copied -> copyFailedMessage
                                                                    imageClipboard.confirmsCopy -> null
                                                                    else -> imageCopiedMessage
                                                                }

                                                                message?.let {
                                                                    Toast
                                                                        .makeText(context, it, Toast.LENGTH_SHORT)
                                                                        .show()
                                                                }
                                                            }
                                                        }
                                                    )
                                                }

                                                val openablePath = viewModel.openablePath(currentFile)
                                                if (openablePath != null &&
                                                    currentFile.category != FileCategory.VIDEO &&
                                                    currentFile.category != FileCategory.AUDIO
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(Res.string.preview_open_with)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            openWith(
                                                                context,
                                                                openablePath,
                                                                currentFile.mimeType,
                                                                openWithTitle
                                                            )
                                                        }
                                                    )
                                                }

                                                if (currentFile.hasLocalCopy) {
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(Res.string.preview_share_copy)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            shareFile(context, currentFile, shareChooserTitle)
                                                        }
                                                    )
                                                }

                                                if (currentFile.hasRemoteCopy && !currentFile.hasLocalCopy) {
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(Res.string.common_download)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            viewModel.download(currentFile)
                                                        }
                                                    )
                                                }

                                                if (!currentFile.hasRemoteCopy) {
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(Res.string.common_upload)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            viewModel.upload(currentFile)
                                                        }
                                                    )
                                                }

                                                if (currentFile.hasRemoteCopy && currentFile.hasLocalCopy) {
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(Res.string.common_free_space)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            viewModel.freeUpSpace(currentFile)
                                                        }
                                                    )
                                                }

                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(
                                                                if (currentFile.isHidden) {
                                                                    Res.string.files_unhide
                                                                } else {
                                                                    Res.string.files_hide
                                                                }
                                                            )
                                                        )
                                                    },
                                                    onClick = {
                                                        showOverflow = false
                                                        viewModel.setHidden(currentFile, !currentFile.isHidden)
                                                    }
                                                )

                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(
                                                                if (currentFile.isArchived) {
                                                                    Res.string.preview_unarchive
                                                                } else {
                                                                    Res.string.preview_archive
                                                                }
                                                            )
                                                        )
                                                    },
                                                    onClick = {
                                                        showOverflow = false
                                                        viewModel.setArchived(
                                                            currentFile,
                                                            !currentFile.isArchived
                                                        )
                                                    }
                                                )

                                                DropdownMenuItem(
                                                    text = { Text(stringResource(Res.string.common_rename)) },
                                                    onClick = {
                                                        showOverflow = false
                                                        renameTarget = currentFile
                                                    }
                                                )

                                                DropdownMenuItem(
                                                    text = { Text(stringResource(Res.string.common_move_trash)) },
                                                    onClick = {
                                                        showOverflow = false
                                                        deleteTarget = currentFile
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (previewBackdrop != null) {
                                Color.Transparent
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            }
                        )
                    )
                }
            }
        }
    }

    renameTarget?.let { file ->
        RenameDialog(
            title = stringResource(Res.string.common_rename_file),
            initialValue = file.name,
            confirmLabel = stringResource(Res.string.common_rename),
            onConfirm = {
                viewModel.rename(file, it)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }

    deleteTarget?.let { file ->
        ConfirmDialog(
            title = stringResource(Res.string.preview_move_to_trash),
            message = stringResource(Res.string.preview_confirm_trash_file_message, file.name),
            confirmLabel = stringResource(Res.string.common_move_trash),
            destructive = true,
            onConfirm = {
                viewModel.moveToTrash(file)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    infoTarget?.let { file ->
        FileInfoSheet(file = file, onDismiss = viewModel::dismissInfo)
    }
}

private suspend fun playInAnotherApp(
    context: Context,
    file: DriveFile,
    viewModel: PreviewViewModel
): PlayFailure? {
    val local = file.localPath?.let(::File)?.takeIf { it.isFile }
    val uri = if (local != null) {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", local)
    } else {
        val url = viewModel.externalStreamUrl(file) ?: return PlayFailure.NO_STREAM
        StreamingService.start(context, file.name)
        Uri.parse(url)
    }

    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, file.mimeType.ifBlank { "video/*" })
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    return try {
        context.startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        PlayFailure.NO_APP
    }
}

private fun shareFile(context: Context, file: DriveFile, chooserTitle: String) {
    val localPath = file.localPath ?: return

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        File(localPath)
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = file.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(
        Intent.createChooser(
            intent,
            chooserTitle
        )
    )
}
