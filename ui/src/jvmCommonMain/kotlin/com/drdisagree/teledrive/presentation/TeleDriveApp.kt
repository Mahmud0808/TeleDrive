package com.drdisagree.teledrive.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocaleList
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.core.files.PendingShare
import com.drdisagree.teledrive.core.security.AppLockManager
import com.drdisagree.teledrive.core.update.AppUpdater
import com.drdisagree.teledrive.domain.model.AppLanguage
import com.drdisagree.teledrive.domain.model.AppTheme
import com.drdisagree.teledrive.presentation.applock.HiddenLock
import com.drdisagree.teledrive.presentation.applock.LocalHiddenLock
import com.drdisagree.teledrive.presentation.applock.LockScreen
import com.drdisagree.teledrive.presentation.components.LocalCompactLayout
import com.drdisagree.teledrive.presentation.components.LocalFolderSizeBelowCount
import com.drdisagree.teledrive.presentation.components.LocalFullNames
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassDialogBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassDialogBackdropSlot
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.glassSource
import com.drdisagree.teledrive.presentation.components.glass.liquidGlassSupported
import com.drdisagree.teledrive.presentation.components.glass.rememberGlassBackdrop
import com.drdisagree.teledrive.presentation.components.SessionBrokenDialog
import com.drdisagree.teledrive.presentation.components.DamagedUploadsDialog
import com.drdisagree.teledrive.presentation.components.UpdateDialog
import com.drdisagree.teledrive.presentation.platform.LocalAppVersion
import com.drdisagree.teledrive.presentation.platform.LocalUrlOpener
import com.drdisagree.teledrive.presentation.theme.TeleDriveTheme
import com.drdisagree.teledrive.presentation.theme.systemDarkTheme
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import com.drdisagree.teledrive.presentation.common.platformConfiguration
import com.drdisagree.teledrive.presentation.scaffold.MainScaffold
import com.drdisagree.teledrive.core.common.NotificationTarget
import com.drdisagree.teledrive.presentation.components.BlockingProgressDialog
import com.drdisagree.teledrive.presentation.components.LocalCanEdit
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_opening_drive
import org.jetbrains.compose.resources.stringResource

@Composable
fun TeleDriveApp(
    pendingShare: PendingShare,
    notificationTarget: NotificationTarget? = null,
    onTargetHandled: () -> Unit = {},
    viewModel: AppViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val latestState by viewModel.uiState.collectAsState()
    val hiddenLocked = state.hiddenLocked || latestState.hiddenLocked
    val appLockManager = koinInject<AppLockManager>()
    val appUpdater = koinInject<AppUpdater>()
    val hiddenLock = remember(hiddenLocked, appLockManager) {
        HiddenLock(
            locked = hiddenLocked,
            onUnlock = appLockManager::unlockHidden,
            onScreenChanged = appLockManager::onHiddenScreenChanged
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppStopped()
                Lifecycle.Event.ON_START -> viewModel.onAppStarted()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val darkTheme = when (state.theme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> systemDarkTheme()
    }

    val updateSession by viewModel.updateSession.collectAsStateWithLifecycle()
    val sessionBroken by viewModel.sessionBroken.collectAsStateWithLifecycle()
    val sessionRevoked by viewModel.sessionRevoked.collectAsStateWithLifecycle()
    val damagedUploadNames by viewModel.damagedUploadNames.collectAsStateWithLifecycle()
    val canEdit by viewModel.canEdit.collectAsStateWithLifecycle()
    val switchingDrive by viewModel.switchingDrive.collectAsStateWithLifecycle()
    val urlOpener = LocalUrlOpener.current

    val systemLocaleList = LocalLocaleList.current
    val targetLocaleList = remember(state.language, systemLocaleList) {
        when (state.language) {
            AppLanguage.SYSTEM -> systemLocaleList
            else -> LocaleList(Locale(state.language.code))
        }
    }

    val layoutDirection = remember(state.language, targetLocaleList) {
        val effective = when (state.language) {
            AppLanguage.SYSTEM -> AppLanguage.fromCode(targetLocaleList.localeList.firstOrNull()?.language)
            else -> state.language
        }

        if (effective.rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr
    }

    val systemDefault = remember { java.util.Locale.getDefault() }
    val configuration = platformConfiguration()
    remember(state.language, configuration) {
        java.util.Locale.setDefault(
            when (state.language) {
                AppLanguage.SYSTEM -> systemDefault
                else -> java.util.Locale.forLanguageTag(state.language.code)
            }
        )
        true
    }

    val liquidGlass = state.liquidGlass && liquidGlassSupported

    TeleDriveTheme(
        darkTheme = darkTheme,
        themeColor = state.themeColor,
        themeStyle = state.themeStyle,
        pureBlack = state.pureBlack
    ) {
        val dialogBackdrop = if (liquidGlass) rememberGlassBackdrop() else null
        val dialogBackdropSlot = LocalGlassDialogBackdropSlot.current
        SideEffect { dialogBackdropSlot?.value = dialogBackdrop }

        CompositionLocalProvider(
            (LocalLocaleList as ProvidableCompositionLocal<LocaleList>) provides targetLocaleList,
            LocalLayoutDirection provides layoutDirection,
            LocalCompactLayout provides state.compactLayout,
            LocalFullNames provides state.showFullNames,
            LocalFolderSizeBelowCount provides state.folderSizeBelowCount,
            LocalLiquidGlass provides liquidGlass,
            LocalHiddenLock provides hiddenLock,
            LocalCanEdit provides canEdit,
            LocalGlassDialogBackdrop provides dialogBackdrop
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .glassSource(dialogBackdrop)
            ) {
                when {
                    state.loading -> Box(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )

                    state.locked -> LockScreen(onUnlocked = viewModel::unlock)

                    else -> MainScaffold(
                        pendingShare = pendingShare,
                        onboardingComplete = state.onboardingComplete,
                        notificationTarget = notificationTarget,
                        onTargetHandled = onTargetHandled,
                        onOpenDrive = viewModel::openDrive,
                        onUpdateRequested = { viewModel.checkForUpdate(force = true) },
                        driveMissing = viewModel.driveMissing
                    )
                }
            }

            if (sessionBroken || sessionRevoked) {
                SessionBrokenDialog(
                    revoked = sessionRevoked && !sessionBroken,
                    onSignInAgain = viewModel::resetSession
                )
            }

            if (switchingDrive && !state.locked) {
                BlockingProgressDialog(message = stringResource(Res.string.channels_opening_drive))
            }

            if (damagedUploadNames.isNotEmpty() && !state.loading && !state.locked) {
                DamagedUploadsDialog(
                    fileNames = damagedUploadNames,
                    onDismiss = viewModel::dismissDamagedUploads
                )
            }

            updateSession?.takeIf { !state.loading && !state.locked && it.dialogVisible }?.let { session ->
                UpdateDialog(
                    session = session,
                    currentVersion = LocalAppVersion.current,
                    onOpenUrl = urlOpener::open,
                    onDownload = appUpdater::startDownload,
                    onCancel = appUpdater::cancelDownload,
                    onRetry = appUpdater::startDownload,
                    onInstall = appUpdater::install,
                    onDismiss = viewModel::dismissUpdate
                )
            }
        }
    }
}
