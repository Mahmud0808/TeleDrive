package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.components.BlockingProgressDialog
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassSnackbarHost
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalFileRevealer
import com.drdisagree.teledrive.presentation.platform.LocalFileSharer
import com.drdisagree.teledrive.presentation.settings.sections.AccountSection
import com.drdisagree.teledrive.presentation.settings.sections.AdvancedSection
import com.drdisagree.teledrive.presentation.settings.sections.AppearanceSection
import com.drdisagree.teledrive.presentation.settings.sections.BackupSection
import com.drdisagree.teledrive.presentation.settings.sections.NotificationsSection
import com.drdisagree.teledrive.presentation.settings.sections.PlaybackSection
import com.drdisagree.teledrive.presentation.settings.sections.SecuritySection
import com.drdisagree.teledrive.presentation.settings.sections.StorageSection
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.settings_cached_previews_thumbnails_temporary
import com.drdisagree.teledrive.resources.settings_clear_cache_action
import com.drdisagree.teledrive.resources.settings_clear_cache_title
import com.drdisagree.teledrive.resources.settings_debug_log_reveal_failed
import com.drdisagree.teledrive.resources.settings_files_stay_telegram_channel
import com.drdisagree.teledrive.resources.settings_log
import com.drdisagree.teledrive.resources.settings_log_telegram
import com.drdisagree.teledrive.resources.settings_logging_out
import com.drdisagree.teledrive.resources.settings_share_debug_log
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsSectionScreen(
    section: SettingsSectionType,
    onOpenChannels: () -> Unit,
    onBack: () -> Unit,
    onOpenExclusions: () -> Unit,
    onOpenProxy: () -> Unit,
    onLoggedOut: () -> Unit,
    target: String? = null,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmLogout by remember { mutableStateOf(false) }
    var confirmClearCache by remember { mutableStateOf(false) }

    val deleteConsentLauncher = LocalDeleteConsentLauncher.current

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    val fileSharer = LocalFileSharer.current
    val fileRevealer = LocalFileRevealer.current
    val logChooserTitle = stringResource(Res.string.settings_share_debug_log)
    val revealFailed = stringResource(Res.string.settings_debug_log_reveal_failed)

    LaunchedEffect(Unit) {
        viewModel.shareRequests.collect { request ->
            if (fileRevealer == null) {
                fileSharer.share(request.paths, request.mimeType, logChooserTitle)
            } else if (request.paths.none(fileRevealer::reveal)) {
                snackbarHostState.showSnackbar(revealFailed)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.deleteConsentRequests.collect { request ->
            deleteConsentLauncher.launch(request) { granted ->
                if (granted) viewModel.freeUpSpace()
            }
        }
    }

    val scrollState = rememberScrollState()
    val lifted by rememberToolbarLift(scrollState)

    GlassScaffold(
        snackbarHost = { GlassSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(section.titleRes)) }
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
        }
    ) { padding ->
        if (state.loading) {
            LoadingState(modifier = Modifier.padding(padding))
            return@GlassScaffold
        }

        val targetTitle = target?.let { name ->
            SettingsSearchEntry.entries
                .firstOrNull { it.name == name && it.section == section }
                ?.let { stringResource(it.titleRes) }
        }
        val searchTarget = rememberSettingsSearchTargetState(
            targetTitle = targetTitle,
            topClearance = padding.calculateTopPadding() + 16.dp,
            bottomClearance = padding.calculateBottomPadding() + 24.dp
        )

        Box {
            CompositionLocalProvider(LocalSettingsSearchTarget provides searchTarget) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                ) {
                    Spacer(Modifier.height(padding.calculateTopPadding() + 8.dp))

                    when (section) {
                        SettingsSectionType.ACCOUNT -> AccountSection(
                            onPickChannel = onOpenChannels,
                            state = state,
                            viewModel = viewModel,
                            onLogout = { confirmLogout = true }
                        )

                        SettingsSectionType.BACKUP -> BackupSection(
                            state = state,
                            viewModel = viewModel,
                            onOpenExclusions = onOpenExclusions
                        )

                        SettingsSectionType.STORAGE -> StorageSection(
                            state = state,
                            viewModel = viewModel,
                            onClearCache = { confirmClearCache = true }
                        )

                        SettingsSectionType.PERMISSIONS ->
                            PermissionsSection(viewModel.permissionChecker)

                        SettingsSectionType.SECURITY -> SecuritySection(state, viewModel)
                        SettingsSectionType.APPEARANCE -> AppearanceSection(state, viewModel)
                        SettingsSectionType.PLAYBACK -> PlaybackSection(state, viewModel)
                        SettingsSectionType.NOTIFICATIONS -> NotificationsSection(state, viewModel)

                        SettingsSectionType.ADVANCED -> AdvancedSection(
                            state = state,
                            viewModel = viewModel,
                            onOpenProxy = onOpenProxy
                        )

                        SettingsSectionType.ABOUT -> AboutSection(state, viewModel)
                    }

                    Spacer(Modifier.height(24.dp + padding.calculateBottomPadding()))
                }
            }

            VerticalScrollbar(
                scrollState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }

    val loggingOut by viewModel.loggingOut.collectAsStateWithLifecycle()
    if (loggingOut) BlockingProgressDialog(message = stringResource(Res.string.settings_logging_out))

    if (confirmLogout) {
        ConfirmDialog(
            title = stringResource(Res.string.settings_log_telegram),
            message = stringResource(Res.string.settings_files_stay_telegram_channel),
            confirmLabel = stringResource(Res.string.settings_log),
            destructive = true,
            onConfirm = {
                confirmLogout = false
                viewModel.logout(onLoggedOut)
            },
            onDismiss = { confirmLogout = false }
        )
    }

    if (confirmClearCache) {
        ConfirmDialog(
            title = stringResource(Res.string.settings_clear_cache_title),
            message = stringResource(Res.string.settings_cached_previews_thumbnails_temporary),
            confirmLabel = stringResource(Res.string.settings_clear_cache_action),
            onConfirm = {
                confirmClearCache = false
                viewModel.clearCache()
            },
            onDismiss = { confirmClearCache = false }
        )
    }
}
