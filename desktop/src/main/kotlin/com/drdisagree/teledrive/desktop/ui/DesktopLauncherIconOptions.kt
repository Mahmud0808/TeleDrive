package com.drdisagree.teledrive.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.domain.model.LauncherIcon
import com.drdisagree.teledrive.presentation.platform.LauncherIconOptions
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.settings_app_icon_note_desktop
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource

object DesktopLauncherIconOptions : LauncherIconOptions {

    override val icons: List<LauncherIcon> = DesktopLauncherIcons

    override val note: StringResource = Res.string.settings_app_icon_note_desktop

    @Composable
    override fun Preview(icon: LauncherIcon, modifier: Modifier) {
        Image(
            painter = painterResource(icon.drawable),
            contentDescription = null,
            modifier = modifier
        )
    }
}
