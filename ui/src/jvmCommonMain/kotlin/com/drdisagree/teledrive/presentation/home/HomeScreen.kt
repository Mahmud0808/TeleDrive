package com.drdisagree.teledrive.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.core.telegram.TelegramConnectionState
import com.drdisagree.teledrive.domain.model.BackupHold
import com.drdisagree.teledrive.domain.model.BackupSessionStatus
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.StorageSlice
import com.drdisagree.teledrive.presentation.collection.CollectionType
import com.drdisagree.teledrive.presentation.common.AgeBucket
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.components.BottomBarSnackbarHost
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glassAwareTopAppBarColors
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.ConnectionDot
import com.drdisagree.teledrive.presentation.components.ConnectionIndicator
import com.drdisagree.teledrive.presentation.components.DriveAvatarSwitcher
import com.drdisagree.teledrive.presentation.components.FileThumbnail
import com.drdisagree.teledrive.presentation.components.GroupedList
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.PermissionWarningCard
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.chartColor
import com.drdisagree.teledrive.presentation.components.iconFor
import com.drdisagree.teledrive.presentation.components.keyboardCollection
import com.drdisagree.teledrive.presentation.components.keyboardCollectionItem
import com.drdisagree.teledrive.presentation.components.label
import com.drdisagree.teledrive.presentation.components.rememberKeyboardCollection
import com.drdisagree.teledrive.presentation.navigation.LocalBottomBarInset
import com.drdisagree.teledrive.presentation.platform.LocalPermissionRequester
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.preview.PreviewSequence
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_backed_up
import com.drdisagree.teledrive.resources.app_name
import com.drdisagree.teledrive.resources.backup_age_days
import com.drdisagree.teledrive.resources.backup_age_hours
import com.drdisagree.teledrive.resources.backup_age_minutes
import com.drdisagree.teledrive.resources.collection_offline_on_device
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_pause
import com.drdisagree.teledrive.resources.common_resume
import com.drdisagree.teledrive.resources.file_count
import com.drdisagree.teledrive.resources.home_active_transfers
import com.drdisagree.teledrive.resources.home_back_up_pending
import com.drdisagree.teledrive.resources.home_backing_up
import com.drdisagree.teledrive.resources.home_backup_all_in_telegram
import com.drdisagree.teledrive.resources.home_backup_at
import com.drdisagree.teledrive.resources.home_backup_auto_off
import com.drdisagree.teledrive.resources.home_backup_just_now
import com.drdisagree.teledrive.resources.home_backup_never
import com.drdisagree.teledrive.resources.home_backup_nothing_to_back_up
import com.drdisagree.teledrive.resources.home_backup_paused
import com.drdisagree.teledrive.resources.home_backup_waiting_charger
import com.drdisagree.teledrive.resources.home_backup_waiting_wifi
import com.drdisagree.teledrive.resources.home_cancel_backup_action
import com.drdisagree.teledrive.resources.home_cancel_backup_title
import com.drdisagree.teledrive.resources.home_choose_folders
import com.drdisagree.teledrive.resources.home_deleted_files_kept_removal
import com.drdisagree.teledrive.resources.home_failed_count
import com.drdisagree.teledrive.resources.home_lock_app
import com.drdisagree.teledrive.resources.home_not_backed_up_count
import com.drdisagree.teledrive.resources.home_open_drives
import com.drdisagree.teledrive.resources.home_queued_uploads_discarded_files
import com.drdisagree.teledrive.resources.home_saving_changes
import com.drdisagree.teledrive.resources.home_saving_changes_left
import com.drdisagree.teledrive.resources.home_saving_folder_changes
import com.drdisagree.teledrive.resources.home_scan_now
import com.drdisagree.teledrive.resources.home_scanning
import com.drdisagree.teledrive.resources.home_section_favorites
import com.drdisagree.teledrive.resources.home_section_recent
import com.drdisagree.teledrive.resources.home_section_storage
import com.drdisagree.teledrive.resources.home_session_progress
import com.drdisagree.teledrive.resources.home_status_connected
import com.drdisagree.teledrive.resources.home_status_connecting
import com.drdisagree.teledrive.resources.home_status_offline
import com.drdisagree.teledrive.resources.home_status_syncing
import com.drdisagree.teledrive.resources.home_status_rebuilding
import com.drdisagree.teledrive.resources.home_sync_now
import com.drdisagree.teledrive.resources.home_transfer_history
import com.drdisagree.teledrive.resources.home_transfer_history_subtitle
import com.drdisagree.teledrive.resources.home_waiting_count
import com.drdisagree.teledrive.resources.trash
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onOpenFile: (String, PreviewSequence) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenCollection: (CollectionType) -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenAllFiles: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenBackupSettings: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()
    var lastConnectionStatus by remember { mutableStateOf<ConnectionStatus?>(null) }
    val scanning by viewModel.scanning.collectAsStateWithLifecycle()
    val pendingSync by viewModel.pendingSync.collectAsStateWithLifecycle()
    var shownSync by remember { mutableStateOf(pendingSync) }
    if (pendingSync.visible) shownSync = pendingSync
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionRequester = LocalPermissionRequester.current
    val capabilities = LocalPlatformCapabilities.current

    val lockedFiles by viewModel.lockedFilesPrompt.collectAsStateWithLifecycle()
    if (lockedFiles > 0) {
        EncryptedFilesDialog(
            count = lockedFiles,
            onOpenSettings = {
                viewModel.dismissLockedFilesPrompt()
                onOpenSecuritySettings()
            },
            onDismiss = viewModel::dismissLockedFilesPrompt
        )
    }

    var confirmCancelBackup by remember { mutableStateOf<String?>(null) }
    confirmCancelBackup?.let { sessionId ->
        ConfirmDialog(
            title = stringResource(Res.string.home_cancel_backup_title),
            message = stringResource(Res.string.home_queued_uploads_discarded_files),
            confirmLabel = stringResource(Res.string.home_cancel_backup_action),
            destructive = true,
            onConfirm = {
                confirmCancelBackup = null
                viewModel.cancelBackup(sessionId)
            },
            onDismiss = { confirmCancelBackup = null }
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val status = rememberConnectionStatus(
        offline = state.offline,
        connection = state.connection,
        known = !state.loading,
        claimFirstConnect = viewModel::claimFirstConnect
    )
    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    GlassScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { BottomBarSnackbarHost(snackbarHostState) },
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(Res.string.app_name)) },
                subtitle = {
                    AnimatedVisibility(
                        visible = status != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val shown = status ?: lastConnectionStatus
                        if (shown != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ConnectionDot(status = shown.indicator)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(shown.labelRes))
                            }
                        }
                    }
                    lastConnectionStatus = status ?: lastConnectionStatus
                },
                actions = {
                    if (state.appLockEnabled) {
                        GlassToolbarItem {
                            IconButton(onClick = viewModel::lockNow) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = stringResource(Res.string.home_lock_app)
                                )
                            }
                        }
                    }
                    state.activeChannel?.let { channel ->
                        val driveCount by viewModel.driveCount.collectAsStateWithLifecycle()
                        IconButton(
                            onClick = onOpenChannels,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            DriveAvatarSwitcher(
                                channel = channel,
                                canCycle = driveCount > 1,
                                onCycle = viewModel::cycleDrive,
                                size = AVATAR_SIZE,
                                contentDescription = stringResource(
                                    Res.string.home_open_drives
                                )
                            )
                        }
                    }
                },
                colors = glassAwareTopAppBarColors(),
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        if (state.loading) {
            HomeSkeleton(
                sections = sections,
                showBackupCard = capabilities.supportsAutoBackup,
                contentPadding = padding.add(
                    horizontal = 16.dp,
                    top = 8.dp,
                    bottom = 24.dp + LocalBottomBarInset.current
                )
            )
            return@GlassScaffold
        }
        Box {
            val homeListState = rememberLazyListState()
            LazyColumn(
                state = homeListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding.add(
                    horizontal = 16.dp,
                    top = 8.dp,
                    bottom = 24.dp + LocalBottomBarInset.current
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.missingPermissions.isNotEmpty()) {
                    item(key = "permissions") {
                        Column(Modifier.animateItem()) {
                            PermissionWarningCard(
                                missing = state.missingPermissions,
                                onGrant = {
                                    permissionRequester.request(state.missingPermissions) {
                                        viewModel.refreshPermissions()
                                    }
                                }
                            )
                        }
                    }
                }
                if (capabilities.supportsAutoBackup) {
                    item(key = "backup") {
                        Column(Modifier.animateItem()) {
                            BackupCard(
                                state = state,
                                scanning = scanning,
                                onChooseFolders = onOpenBackupSettings,
                                onScanNow = viewModel::scanNow,
                                onBackUpPending = viewModel::backUpPending,
                                onPause = viewModel::pauseBackup,
                                onResume = viewModel::resumeBackup,
                                onCancel = { confirmCancelBackup = it }
                            )
                        }
                    }
                }
                if (pendingSync.visible) {
                    item(key = "pending-sync") {
                        Column(Modifier.animateItem()) {
                            PendingSyncCard(pending = shownSync, onSyncNow = viewModel::syncNow)
                        }
                    }
                }
                if (state.favoriteFolders.isNotEmpty()) {
                    item(key = "favorites") {
                        Column(Modifier.animateItem()) {
                            SectionHeader(stringResource(Res.string.home_section_favorites))
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                state.favoriteFolders.take(5).forEach { folder ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable(role = Role.Button) { onOpenFolder(folder.id) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            folder.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (state.showRecentSection && state.recentFiles.isNotEmpty()) {
                    item(key = "recent") {
                        Column(Modifier.animateItem()) {
                            SectionHeader(stringResource(Res.string.home_section_recent))
                            Spacer(Modifier.height(8.dp))
                            val recentState = rememberLazyListState()
                            val recentKeyboard = rememberKeyboardCollection(recentState, horizontal = true)
                            Column {
                                LazyRow(
                                    state = recentState,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.keyboardCollection(
                                        recentKeyboard,
                                        state.recentFiles.size,
                                        label = stringResource(Res.string.home_section_recent)
                                    )
                                ) {
                                    itemsIndexed(state.recentFiles, key = { _, it -> it.id }) { index, file ->
                                        Column(
                                            modifier = Modifier
                                                .keyboardCollectionItem(recentKeyboard, index)
                                                .width(112.dp)
                                                .clip(MaterialTheme.shapes.large)
                                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                                .clickable(role = Role.Button) {
                                                    onOpenFile(
                                                        file.id,
                                                        PreviewSequence(
                                                            sortField = FileSortField.DATE_ADDED,
                                                            sortDirection = SortDirection.DESCENDING
                                                        )
                                                    )
                                                }
                                                .padding(6.dp)
                                        ) {
                                            FileThumbnail(
                                                file = file,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(100.dp)
                                                    .clip(MaterialTheme.shapes.medium)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = file.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 2.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalScrollbar(recentState, Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
                if (state.storage.isNotEmpty()) {
                    item(key = "storage") {
                        Column(Modifier.animateItem()) {
                            SectionHeader(stringResource(Res.string.home_section_storage))
                            Spacer(Modifier.height(8.dp))
                            StorageCard(
                                slices = state.storage,
                                onOpenAllFiles = onOpenAllFiles,
                                onOpenCategory = onOpenCategory,
                                modifier = Modifier.focusable(
                                    enabled = LocalPlatformCapabilities.current.usesRemoteControl
                                )
                            )
                        }
                    }
                }
                item(key = "collections") {
                    Column(Modifier.animateItem()) {
                        CollectionLinks(
                            showArchived = state.showArchivedSection,
                            showHidden = state.showHiddenSection,
                            activeTransferCount = state.activeTransferCount,
                            offlineBytes = state.offlineBytes,
                            onOpenCollection = onOpenCollection,
                            onOpenDuplicates = onOpenDuplicates,
                            onOpenTransfers = onOpenTransfers,
                            onOpenTrash = onOpenTrash
                        )
                    }
                }
            }
            VerticalScrollbar(homeListState, PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()))
        }
    }
}

@Composable
private fun CollectionLinks(
    showArchived: Boolean,
    showHidden: Boolean,
    activeTransferCount: Int,
    offlineBytes: Long,
    onOpenCollection: (CollectionType) -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit
) {
    GroupedList(horizontalPadding = 0.dp) {
        CollectionType.entries.forEach { collection ->
            val visible = when (collection) {
                CollectionType.ARCHIVED -> showArchived
                CollectionType.HIDDEN -> showHidden
                else -> true
            }
            add(visible = visible) {
                CollectionRow(
                    icon = collection.icon,
                    title = collection.plainTitle ?: stringResource(collection.titleRes!!),
                    subtitle = if (
                        collection == CollectionType.AVAILABLE_OFFLINE && offlineBytes > 0
                    ) {
                        stringResource(
                            Res.string.collection_offline_on_device,
                            Formatters.bytes(offlineBytes)
                        )
                    } else {
                        collection.plainSubtitle ?: stringResource(collection.subtitleRes!!)
                    },
                    onClick = { onOpenCollection(collection) }
                )
            }
        }
        add {
            CollectionRow(
                icon = Icons.Filled.ContentCopy,
                title = "Duplicates",
                subtitle = "Find and clean up copies of the same file",
                onClick = onOpenDuplicates
            )
        }
        add {
            CollectionRow(
                icon = Icons.Filled.SwapVert,
                title = stringResource(Res.string.home_transfer_history),
                subtitle = if (activeTransferCount > 0) {
                    stringResource(Res.string.home_active_transfers, activeTransferCount)
                } else {
                    stringResource(Res.string.home_transfer_history_subtitle)
                },
                onClick = onOpenTransfers
            )
        }
        add {
            CollectionRow(
                icon = Icons.Filled.Delete,
                title = stringResource(Res.string.trash),
                subtitle = stringResource(Res.string.home_deleted_files_kept_removal),
                onClick = onOpenTrash
            )
        }
    }
}

@Composable
private fun PendingSyncCard(pending: PendingSync, onSyncNow: () -> Unit) {
    GroupedList(horizontalPadding = 0.dp) {
        add {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudSync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.home_saving_changes),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = if (pending.files > 0) {
                            pluralStringResource(
                                Res.plurals.home_saving_changes_left,
                                pending.files,
                                pending.files
                            )
                        } else {
                            stringResource(Res.string.home_saving_folder_changes)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onSyncNow, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.home_sync_now))
                }
            }
        }
    }
}

@Composable
private fun CollectionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { heading() }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BackupCard(
    state: HomeUiState,
    scanning: Boolean,
    onChooseFolders: () -> Unit,
    onScanNow: () -> Unit,
    onBackUpPending: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        val statusIcon = when {
            state.rebuilding -> Icons.Filled.CloudSync
            state.failedCount > 0 -> Icons.Outlined.ErrorOutline
            state.activeBackup?.status == BackupSessionStatus.PAUSED -> Icons.Filled.CloudSync
            state.pendingCount > 0 -> Icons.Filled.CloudUpload
            state.offline -> Icons.Filled.CloudOff
            else -> Icons.Filled.CloudDone
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                        )
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = when {
                            state.activeBackup?.status == BackupSessionStatus.RUNNING ->
                                stringResource(
                                    when (state.backupHold) {
                                        BackupHold.CHARGER -> Res.string.home_backup_waiting_charger
                                        BackupHold.WIFI -> Res.string.home_backup_waiting_wifi
                                        null -> Res.string.home_backing_up
                                    }
                                )

                            state.activeBackup?.status == BackupSessionStatus.PAUSED ->
                                stringResource(Res.string.home_backup_paused)

                            state.rebuilding -> stringResource(Res.string.home_status_rebuilding)
                            state.totalFiles == 0 ->
                                stringResource(Res.string.home_backup_nothing_to_back_up)

                            state.failedCount > 0 ->
                                stringResource(Res.string.home_failed_count, state.failedCount)

                            state.pendingCount > 0 ->
                                stringResource(Res.string.home_waiting_count, state.pendingCount)

                            state.backedUpCount < state.totalFiles -> stringResource(
                                Res.string.home_not_backed_up_count,
                                state.totalFiles - state.backedUpCount
                            )

                            else -> stringResource(Res.string.app_backed_up)
                        },
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = backupFreshnessLabel(
                            autoBackupEnabled = state.autoBackupEnabled,
                            lastBackupAt = state.lastBackupAt,
                            totalFiles = state.totalFiles,
                            backedUpCount = state.backedUpCount
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
            var lastSession by remember { mutableStateOf(state.activeBackup) }
            state.activeBackup?.let { lastSession = it }
            AnimatedVisibility(
                visible = state.activeBackup != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                lastSession?.let { session ->
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val sessionButtonColors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentColor = MaterialTheme.colorScheme.primaryContainer
                            )
                            if (session.status == BackupSessionStatus.PAUSED) {
                                Button(
                                    onClick = { onResume(session.id) },
                                    shapes = ButtonDefaults.shapes(),
                                    colors = sessionButtonColors
                                ) { Text(stringResource(Res.string.common_resume)) }
                            } else {
                                Button(
                                    onClick = { onPause(session.id) },
                                    shapes = ButtonDefaults.shapes(),
                                    colors = sessionButtonColors
                                ) { Text(stringResource(Res.string.common_pause)) }
                            }
                            OutlinedButton(
                                onClick = { onCancel(session.id) },
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                        .copy(alpha = 0.5f)
                                )
                            ) { Text(stringResource(Res.string.common_cancel)) }
                        }
                        Spacer(Modifier.height(12.dp))
                        LinearWavyProgressIndicator(
                            progress = { session.progress },
                            amplitude = {
                                if (session.status == BackupSessionStatus.RUNNING) 1f else 0f
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(
                                Res.string.home_session_progress,
                                session.completedFiles,
                                session.totalFiles
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = state.rebuilding && state.activeBackup == null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            AnimatedVisibility(
                visible = state.activeBackup == null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    val foldersSelected = state.backupFoldersSelected
                    val pending = state.localOnlyCount
                    Button(
                        onClick = when {
                            pending > 0 -> onBackUpPending
                            foldersSelected -> onScanNow
                            else -> onChooseFolders
                        },
                        shapes = ButtonDefaults.shapes(),
                        enabled = !scanning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            contentColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Text(
                            when {
                                scanning -> stringResource(Res.string.home_scanning)
                                pending > 0 -> pluralStringResource(
                                    Res.plurals.home_back_up_pending,
                                    pending,
                                    pending
                                )

                                foldersSelected -> stringResource(Res.string.home_scan_now)
                                else -> stringResource(Res.string.home_choose_folders)
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Only shown when connectivity needs attention; a recovery shows briefly, then the row goes. */
@Composable
internal fun rememberConnectionStatus(
    offline: Boolean,
    connection: TelegramConnectionState,
    known: Boolean,
    claimFirstConnect: () -> Boolean
): ConnectionStatus? {
    val problem = when {
        !known -> null
        offline -> ConnectionStatus(
            ConnectionIndicator.OFFLINE,
            Res.string.home_status_offline
        )

        connection == TelegramConnectionState.READY -> null

        connection == TelegramConnectionState.UPDATING -> ConnectionStatus(
            ConnectionIndicator.WORKING,
            Res.string.home_status_syncing
        )

        else -> ConnectionStatus(
            ConnectionIndicator.WORKING,
            Res.string.home_status_connecting
        )
    }
    var shown by remember { mutableStateOf<ConnectionStatus?>(null) }
    var showRecovered by remember { mutableStateOf(false) }

    LaunchedEffect(problem, known) {
        if (problem != null) {
            showRecovered = false
            shown = problem
        } else if (shown != null || (known && claimFirstConnect())) {
            shown = null
            showRecovered = true
            delay(RECOVERED_VISIBLE_MS.milliseconds)
            showRecovered = false
        }
    }

    return shown ?: if (showRecovered) {
        ConnectionStatus(ConnectionIndicator.CONNECTED, Res.string.home_status_connected)
    } else {
        null
    }
}

@Composable
private fun StorageCard(
    slices: List<StorageSlice>,
    onOpenAllFiles: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalBytes = remember(slices) { slices.sumOf { it.totalBytes } }
    val totalFiles = remember(slices) { slices.sumOf { it.fileCount } }
    if (totalBytes <= 0L) return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenAllFiles)
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = Formatters.bytes(totalBytes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = pluralStringResource(Res.plurals.file_count, totalFiles, totalFiles),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            StorageBar(
                slices = slices,
                totalBytes = totalBytes,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(12.dp))
            StorageLegend(slices = slices, onOpenCategory = onOpenCategory)
        }
    }
}

/** Every slice keeps a sliver, so nothing vanishes entirely. */
@Composable
private fun StorageBar(
    slices: List<StorageSlice>,
    totalBytes: Long,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT),
        horizontalArrangement = Arrangement.spacedBy(BAR_GAP)
    ) {
        slices.forEach { slice ->
            val fraction = (slice.totalBytes.toFloat() / totalBytes).coerceAtLeast(MIN_SLICE)
            Box(
                modifier = Modifier
                    .weight(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(slice.category.chartColor())
            )
        }
    }
}

private val LegendTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyLarge

@Composable
private fun StorageLegend(
    slices: List<StorageSlice>,
    onOpenCategory: (FileCategory) -> Unit
) {
    val counts = slices.map { slice ->
        pluralStringResource(Res.plurals.file_count, slice.fileCount, slice.fileCount)
    }
    val sizes = slices.map { Formatters.bytes(it.totalBytes) }
    val style = LegendTextStyle
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val countWidth = with(density) {
        counts.maxOf { measurer.measure(it, style).size.width }.toDp()
    }
    val sizeWidth = with(density) {
        sizes.maxOf { measurer.measure(it, style).size.width }.toDp()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        slices.forEachIndexed { index, slice ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onOpenCategory(slice.category) }
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = 20.dp, vertical = LEGEND_ROW_GAP),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = iconFor(slice.category),
                    contentDescription = null,
                    tint = slice.category.chartColor(),
                    modifier = Modifier.size(LEGEND_ICON)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = slice.category.label(),
                    style = style,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = counts[index],
                    style = style,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(countWidth)
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = sizes[index],
                    style = style,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(sizeWidth)
                )
            }
        }
    }
}

@Composable
private fun backupFreshnessLabel(
    autoBackupEnabled: Boolean,
    lastBackupAt: Long?,
    totalFiles: Int,
    backedUpCount: Int
): String = when {
    !autoBackupEnabled -> stringResource(Res.string.home_backup_auto_off)
    /* Files indexed from an existing channel are already safe even though this
       device never ran a session, so claiming "no backup yet" would be wrong. */
    lastBackupAt == null && totalFiles > 0 && backedUpCount >= totalFiles ->
        stringResource(Res.string.home_backup_all_in_telegram)

    lastBackupAt == null -> stringResource(Res.string.home_backup_never)
    else -> when (val age = Formatters.relativeAge(lastBackupAt)) {
        AgeBucket.JustNow -> stringResource(Res.string.home_backup_just_now)
        is AgeBucket.Minutes -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_minutes, age.value, age.value)
        )

        is AgeBucket.Hours -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_hours, age.value, age.value)
        )

        is AgeBucket.Days -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_days, age.value, age.value)
        )

        is AgeBucket.Longer -> stringResource(
            Res.string.home_backup_at,
            Formatters.date(age.epochMillis)
        )
    }
}

private val AVATAR_SIZE = 32.dp
private const val RECOVERED_VISIBLE_MS = 2_000L
private val BAR_HEIGHT = 14.dp
private val BAR_GAP = 3.dp
private val LEGEND_ICON = 20.dp
private const val MIN_SLICE = 0.02f
private val LEGEND_ROW_GAP = 12.dp
