package com.drdisagree.teledrive.presentation.preview

import com.drdisagree.teledrive.presentation.components.glass.rememberGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.glassSource
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassMenuBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.KeyEvent
import android.view.WindowManager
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.PipController
import com.drdisagree.teledrive.core.media.TelegramDataSourceFactory
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.downloads.DownloadConflictDialog
import com.drdisagree.teledrive.presentation.preview.document.DocumentFormat
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.FileInfoSheet
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.RenameDialog
import com.drdisagree.teledrive.presentation.platform.rememberIsTv
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_rename_file
import com.drdisagree.teledrive.resources.note_edit_action
import com.drdisagree.teledrive.resources.preview_confirm_trash_file_message
import com.drdisagree.teledrive.resources.preview_file_info
import com.drdisagree.teledrive.resources.preview_move_to_trash
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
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
    val mediaQueue by viewModel.mediaQueue.collectAsStateWithLifecycle()
    val infoTarget by viewModel.infoTarget.collectAsStateWithLifecycle()
    val backgroundPlayback by viewModel.backgroundPlayback.collectAsStateWithLifecycle()
    val autoplayMedia by viewModel.autoplayMedia.collectAsStateWithLifecycle()
    val preferredAudioLanguage by viewModel.preferredAudioLanguage.collectAsStateWithLifecycle()
    val preferredSubtitleLanguage by
    viewModel.preferredSubtitleLanguage.collectAsStateWithLifecycle()
    val storedTextScale by viewModel.textScale.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val playScope = rememberCoroutineScope()
    val dataSourceFactory = koinInject<TelegramDataSourceFactory>()

    var renameTarget by remember { mutableStateOf<DriveFile?>(null) }
    var moveTarget by remember { mutableStateOf<DriveFile?>(null) }
    var copyTarget by remember { mutableStateOf<DriveFile?>(null) }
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

    val pagerState = key(state.windowGeneration) {
        rememberPagerState(
            initialPage = state.initialIndex.coerceIn(0, state.files.lastIndex),
            pageCount = { state.files.size }
        )
    }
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
    var autoAdvanceInFlight by remember { mutableStateOf(false) }
    var pendingStartId by remember { mutableStateOf<String?>(null) }
    val playerSession = remember { PlayerSession() }
    val inPipMode by koinInject<PipController>().inPipMode.collectAsStateWithLifecycle()
    val chromeShown = (chromeVisible || !immersive) && !inPipMode

    val view = LocalView.current
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentFiles by rememberUpdatedState(state.files)

    // Hold the screen awake across the brief player teardown/prepare gap during video autoplay.
    DisposableEffect(autoAdvanceInFlight, view) {
        if (autoAdvanceInFlight) view.keepScreenOn = true
        onDispose {
            if (autoAdvanceInFlight) view.keepScreenOn = false
        }
    }

    LaunchedEffect(autoAdvanceInFlight) {
        if (!autoAdvanceInFlight) return@LaunchedEffect
        delay(AUTO_ADVANCE_WAKE_TIMEOUT_MS.milliseconds)
        autoAdvanceInFlight = false
    }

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

    val navigateToMedia: (String, Boolean) -> Unit = { targetId, fromAutoplay ->
        val keepAwakeForVideo = fromAutoplay && currentFile.category == FileCategory.VIDEO
        autoAdvanceInFlight = keepAwakeForVideo
        pendingStartId = targetId
        pageScope.launch {
            val existingIndex = currentFiles.indexOfFirst { it.id == targetId }
            if (existingIndex < 0) {
                if (viewModel.preparePage(targetId) == null) {
                    autoAdvanceInFlight = false
                    if (pendingStartId == targetId) pendingStartId = null
                }
                return@launch
            }

            val started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            val canAnimate = !fromAutoplay && started && abs(existingIndex - pagerState.currentPage) <= 1
            try {
                if (canAnimate) {
                    pagerState.animateScrollToPage(existingIndex)
                } else {
                    pagerState.scrollToPage(existingIndex)
                }
            } finally {
                if (pagerState.currentPage != existingIndex && pendingStartId == targetId) {
                    pendingStartId = null
                }
            }
        }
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
                val pagePrevId = mediaQueue.previousId(file.id)
                val pageNextId = mediaQueue.nextId(file.id)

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
                    autoplay = autoplayMedia,
                    startRequested = pendingStartId == file.id,
                    onStartHandled = { if (pendingStartId == file.id) pendingStartId = null },
                    showMediaNavigation = mediaQueue.hasMultiple,
                    hasPreviousMedia = pagePrevId != null,
                    hasNextMedia = pageNextId != null,
                    onPreviousMedia = { pagePrevId?.let { navigateToMedia(it, false) } },
                    onNextMedia = { pageNextId?.let { navigateToMedia(it, false) } },
                    onAutoNextMedia = { pageNextId?.let { navigateToMedia(it, true) } },
                    onAutoAdvanceSettled = { autoAdvanceInFlight = false },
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

                                        PreviewOverflowMenu(
                                            expanded = showOverflow,
                                            file = currentFile,
                                            viewModel = viewModel,
                                            scope = playScope,
                                            onDismiss = { showOverflow = false },
                                            onRename = { renameTarget = it },
                                            onMove = { moveTarget = it },
                                            onCopy = { copyTarget = it },
                                            onTrash = { deleteTarget = it }
                                        )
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

    DownloadConflictDialog(viewModel.downloadPrompt)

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

    moveTarget?.let { file ->
        PreviewFolderPicker(
            file = file,
            moving = true,
            viewModel = viewModel,
            onDismiss = { moveTarget = null }
        )
    }

    copyTarget?.let { file ->
        PreviewFolderPicker(
            file = file,
            moving = false,
            viewModel = viewModel,
            onDismiss = { copyTarget = null }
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

    infoTarget?.let { info ->
        FileInfoSheet(
            file = info.file,
            onDismiss = viewModel::dismissInfo,
            folderPath = info.folderPath
        )
    }
}

private const val AUTO_ADVANCE_WAKE_TIMEOUT_MS = 15_000L
