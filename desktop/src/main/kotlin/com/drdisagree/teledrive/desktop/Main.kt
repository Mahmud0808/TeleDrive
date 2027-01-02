package com.drdisagree.teledrive.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.key.Keyer
import coil3.request.Options
import coil3.request.crossfade
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.PendingShare
import com.drdisagree.teledrive.core.logging.DebugLogController
import com.drdisagree.teledrive.core.media.ThumbnailFetcherFactory
import com.drdisagree.teledrive.core.media.ThumbnailModel
import com.drdisagree.teledrive.core.media.ThumbnailStore
import com.drdisagree.teledrive.core.media.thumbnailCacheKey
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.core.transfer.MaintenanceScheduler
import com.drdisagree.teledrive.core.update.AppUpdater
import com.drdisagree.teledrive.core.update.UpdateNotices
import com.drdisagree.teledrive.data.repository.FolderOwnershipRepair
import com.drdisagree.teledrive.data.repository.FileTypeRepair
import com.drdisagree.teledrive.desktop.di.desktopModule
import com.drdisagree.teledrive.desktop.resources.Res as DesktopRes
import com.drdisagree.teledrive.desktop.resources.app_already_running
import com.drdisagree.teledrive.desktop.resources.tray_quits_when_done
import com.drdisagree.teledrive.desktop.resources.tray_running_message
import com.drdisagree.teledrive.desktop.resources.tray_running_title
import com.drdisagree.teledrive.desktop.resources.tray_update_message
import com.drdisagree.teledrive.desktop.resources.tray_update_title
import com.drdisagree.teledrive.desktop.startup.DesktopAutoStart
import com.drdisagree.teledrive.desktop.tray.AppTray
import com.drdisagree.teledrive.desktop.tray.BackgroundReason
import com.drdisagree.teledrive.desktop.tray.DesktopBackgroundPolicy
import com.drdisagree.teledrive.desktop.tray.TrayHint
import com.drdisagree.teledrive.desktop.tray.TrayPresenter
import com.drdisagree.teledrive.desktop.ui.FullscreenController
import com.drdisagree.teledrive.desktop.ui.LocalFullscreenController
import com.drdisagree.teledrive.desktop.ui.ProvideDesktopPlatformActions
import com.drdisagree.teledrive.desktop.ui.drawable
import com.drdisagree.teledrive.desktop.update.UpdateQuitSignal
import com.drdisagree.teledrive.desktop.window.WindowsFullscreen
import com.drdisagree.teledrive.desktop.window.WindowsTitleBar
import com.drdisagree.teledrive.domain.model.AppTheme
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.LauncherIcon
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.presentation.TeleDriveApp
import com.drdisagree.teledrive.presentation.theme.systemDarkTheme
import com.drdisagree.teledrive.resources.Res as SharedRes
import com.drdisagree.teledrive.resources.app_name
import com.sun.jna.Platform
import java.awt.Dimension
import java.awt.Taskbar
import javax.swing.JOptionPane
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.getKoin

fun main(args: Array<String>) {
    startKoin {
        modules(desktopModule)
    }

    val storagePaths = getKoin().get<AppStoragePaths>()
    val instanceSignal = InstanceSignal(storagePaths.filesDir)

    if (!SingleInstanceLock(storagePaths.filesDir).acquire()) {
        if (!instanceSignal.requestShow()) {
            JOptionPane.showMessageDialog(
                null,
                runBlocking { getString(DesktopRes.string.app_already_running) },
                runBlocking { getString(SharedRes.string.app_name) },
                JOptionPane.INFORMATION_MESSAGE
            )
        }
        exitProcess(0)
    }

    val settingsRepository = getKoin().get<SettingsRepository>()
    val startHidden = DesktopAutoStart.BACKGROUND_ARG in args && runBlocking {
        settingsRepository.preferences.first().let { it.onboardingComplete && it.autoBackupEnabled }
    }

    val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    getKoin().get<DebugLogController>().start(
        backgroundScope,
        alwaysVerbose = System.getenv("TELEDRIVE_DEBUG") == "1"
    )

    backgroundScope.launch {
        getKoin().get<AppUpdater>().cleanupOnStart()
        runCatching { getKoin().get<FileTypeRepair>().run() }
        runCatching { getKoin().get<TransferRepository>().recoverOrphanedTransfers() }
        runCatching { getKoin().get<FileRepository>().sweepImportOrphans() }
        runCatching { getKoin().get<FolderOwnershipRepair>().refileStrayFiles() }
        getKoin().get<PublishScheduler>().kick()
        runCatching { getKoin().get<TrashRepository>().repairTrashTree() }

        val prefs = settingsRepository.preferences.first()
        getKoin().get<MaintenanceScheduler>().scheduleAll(
            backupEnabled = prefs.autoBackupEnabled && prefs.backupIntervalHours > 0,
            backupIntervalHours = prefs.backupIntervalHours,
            wifiOnly = prefs.backupWifiOnly,
            chargingOnly = prefs.backupChargingOnly,
            instantBackup = prefs.instantBackupEnabled,
            updateChecks = prefs.updateCheckEnabled
        )
    }

    val autoStart = getKoin().get<DesktopAutoStart>()
    settingsRepository.preferences
        .map { it.onboardingComplete && it.autoBackupEnabled && it.startWithComputer }
        .distinctUntilChanged()
        .onEach { autoStart.apply(it) }
        .launchIn(backgroundScope)

    val backgroundPolicy = getKoin().get<DesktopBackgroundPolicy>()
    val trayHint = TrayHint(storagePaths.filesDir)

    application {
        val windowState = rememberWindowState(width = 1200.dp, height = 800.dp)
        var windowVisible by remember { mutableStateOf(!startHidden) }
        var focusRequests by remember { mutableIntStateOf(0) }
        val backgroundReason by remember { backgroundPolicy.reason }
            .collectAsState(initial = null)
        val keepRunning = backgroundReason?.let { it != BackgroundReason.NONE }
        val tray = remember { TrayPresenter() }

        val showWindow: () -> Unit = {
            windowVisible = true
            windowState.isMinimized = false
            focusRequests += 1
        }

        LaunchedEffect(Unit) {
            instanceSignal.showRequests().collect { showWindow() }
        }

        LaunchedEffect(Unit) {
            getKoin().get<UpdateQuitSignal>().requests.collect { exitApplication() }
        }

        LaunchedEffect(Unit) {
            getKoin().get<UpdateNotices>().found.collect { release ->
                if (!windowVisible) {
                    tray.notify(
                        title = getString(DesktopRes.string.tray_update_title),
                        message = getString(
                            DesktopRes.string.tray_update_message,
                            getString(SharedRes.string.app_name),
                            release.version
                        )
                    )
                }
            }
        }

        LaunchedEffect(windowVisible, keepRunning) {
            if (!windowVisible && keepRunning == false) exitApplication()
        }

        val launcherIcon by remember {
            settingsRepository.preferences.map { it.launcherIcon }.distinctUntilChanged()
        }.collectAsState(initial = LauncherIcon.CLASSIC)
        val appIcon = painterResource(launcherIcon.drawable)

        LaunchedEffect(appIcon) {
            if (Taskbar.isTaskbarSupported() &&
                Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)
            ) {
                runCatching {
                    Taskbar.getTaskbar().iconImage =
                        appIcon.toAwtImage(Density(1f), LayoutDirection.Ltr, Size(512f, 512f))
                }
            }
        }

        val hintTitle = stringResource(DesktopRes.string.tray_running_title)
        val hintMessage = stringResource(DesktopRes.string.tray_running_message)
        val reasonLabel = backgroundReason?.label?.let { stringResource(it) }
        val quitWhenDone = stringResource(DesktopRes.string.tray_quits_when_done)
        val appName = stringResource(SharedRes.string.app_name)

        if (keepRunning == true || !windowVisible) {
            AppTray(
                presenter = tray,
                icon = appIcon,
                tooltip = listOfNotNull(appName, reasonLabel).joinToString(" · "),
                onOpen = showWindow,
                onBackUp = {
                    backgroundScope.launch {
                        getKoin().get<BackupRepository>().startBackup(BackupTrigger.MANUAL)
                    }
                },
                onQuit = ::exitApplication
            )
        }

        Window(
            onCloseRequest = {
                if (keepRunning == true && tray.canReopenWindow) {
                    windowVisible = false

                    if (reasonLabel != null) {
                        tray.notify(reasonLabel, quitWhenDone)
                    } else if (trayHint.claimFirstTime()) {
                        tray.notify(hintTitle, hintMessage)
                    }
                } else {
                    exitApplication()
                }
            },
            visible = windowVisible,
            title = appName,
            icon = appIcon,
            state = windowState
        ) {
            window.minimumSize = Dimension(MIN_WINDOW_WIDTH, MIN_WINDOW_HEIGHT)

            val fullscreenController = remember(window) {
                if (Platform.isWindows()) {
                    val windowsFullscreen = WindowsFullscreen(window)
                    FullscreenController(
                        isFullscreen = { windowsFullscreen.isActive },
                        toggle = windowsFullscreen::toggle
                    )
                } else {
                    FullscreenController(
                        isFullscreen = { windowState.placement == WindowPlacement.Fullscreen },
                        toggle = {
                            windowState.placement =
                                if (windowState.placement == WindowPlacement.Fullscreen) {
                                    WindowPlacement.Floating
                                } else {
                                    WindowPlacement.Fullscreen
                                }
                        }
                    )
                }
            }

            LaunchedEffect(focusRequests) {
                if (focusRequests > 0) window.toFront()
            }

            setSingletonImageLoaderFactory { context ->
                ImageLoader.Builder(context)
                    .components {
                        add(ThumbnailFetcherFactory(getKoin().get<ThumbnailStore>()))
                        add(Keyer<ThumbnailModel> { data, _: Options ->
                            thumbnailCacheKey(data.fileId)
                        })
                    }
                    .crossfade(true)
                    .build()
            }

            val theme by remember {
                settingsRepository.preferences.map { it.theme }.distinctUntilChanged()
            }.collectAsState(initial = AppTheme.SYSTEM)
            val systemDark = systemDarkTheme()
            val darkTitleBar = when (theme) {
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
                AppTheme.SYSTEM -> systemDark
            }

            LaunchedEffect(darkTitleBar) { WindowsTitleBar.setDark(window, darkTitleBar) }

            CompositionLocalProvider(LocalFullscreenController provides fullscreenController) {
                ProvideDesktopPlatformActions {
                    TeleDriveApp(
                        pendingShare = getKoin().get<PendingShare>(),
                        notificationTarget = null,
                        onTargetHandled = {}
                    )
                }
            }
        }
    }
}

private const val MIN_WINDOW_WIDTH = 480
private const val MIN_WINDOW_HEIGHT = 600
