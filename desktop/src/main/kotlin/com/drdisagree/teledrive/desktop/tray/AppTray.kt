package com.drdisagree.teledrive.desktop.tray

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.drdisagree.teledrive.desktop.resources.Res as DesktopRes
import com.drdisagree.teledrive.desktop.resources.tray_back_up_now
import com.drdisagree.teledrive.desktop.resources.tray_open
import com.drdisagree.teledrive.desktop.resources.tray_quit
import com.sun.jna.Platform
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppTray(
    presenter: TrayPresenter,
    icon: Painter,
    tooltip: String,
    onOpen: () -> Unit,
    onBackUp: () -> Unit,
    onQuit: () -> Unit
) {
    val image by rememberUpdatedState(
        remember(icon) { icon.toAwtImage(Density(1f), LayoutDirection.Ltr, iconSize) }
    )
    val currentTooltip by rememberUpdatedState(tooltip)
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnBackUp by rememberUpdatedState(onBackUp)
    val currentOnQuit by rememberUpdatedState(onQuit)

    val openItem = remember { MenuItem().apply { addActionListener { currentOnOpen() } } }
    val backUpItem = remember { MenuItem().apply { addActionListener { currentOnBackUp() } } }
    val quitItem = remember { MenuItem().apply { addActionListener { currentOnQuit() } } }

    val openLabel = stringResource(DesktopRes.string.tray_open)
    val backUpLabel = stringResource(DesktopRes.string.tray_back_up_now)
    val quitLabel = stringResource(DesktopRes.string.tray_quit)

    SideEffect {
        if (openItem.label != openLabel) openItem.label = openLabel
        if (backUpItem.label != backUpLabel) backUpItem.label = backUpLabel
        if (quitItem.label != quitLabel) quitItem.label = quitLabel

        presenter.update { shown ->
            if (shown.image != image) shown.image = image
            if (shown.toolTip != currentTooltip) shown.toolTip = currentTooltip
        }
    }

    LaunchedEffect(presenter) {
        presenter.show {
            val menu = PopupMenu().apply {
                add(openItem)
                add(backUpItem)
                addSeparator()
                add(quitItem)
            }

            TrayIcon(image, currentTooltip, menu).apply {
                isImageAutoSize = true
                addActionListener { currentOnOpen() }
                SystemTray.getSystemTray().add(this)
            }
        }
    }

    DisposableEffect(presenter) {
        onDispose { presenter.hide() }
    }
}

private val iconSize = if (Platform.isWindows()) Size(16f, 16f) else Size(22f, 22f)
