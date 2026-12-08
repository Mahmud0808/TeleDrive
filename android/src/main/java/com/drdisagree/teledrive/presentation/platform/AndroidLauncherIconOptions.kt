package com.drdisagree.teledrive.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.domain.model.LauncherIcon
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.settings_app_icon_note_android
import org.jetbrains.compose.resources.StringResource

object AndroidLauncherIconOptions : LauncherIconOptions {

    override val icons: List<LauncherIcon> = LauncherIconSwitcher.supportedIcons

    override val note: StringResource = Res.string.settings_app_icon_note_android

    @Composable
    override fun Preview(icon: LauncherIcon, modifier: Modifier) {
        AsyncImage(
            model = icon.mipmap,
            contentDescription = null,
            modifier = modifier
        )
    }

    private val LauncherIcon.mipmap: Int
        get() = when (this) {
            LauncherIcon.CLASSIC -> R.mipmap.ic_launcher
            LauncherIcon.LIGHT -> R.mipmap.ic_launcher_light
            LauncherIcon.MIDNIGHT -> R.mipmap.ic_launcher_midnight
            LauncherIcon.GLASS -> R.mipmap.ic_launcher_glass
            LauncherIcon.CLAY -> R.mipmap.ic_launcher_clay
            LauncherIcon.NEON -> R.mipmap.ic_launcher_neon
            LauncherIcon.BLUEPRINT -> R.mipmap.ic_launcher_blueprint
            LauncherIcon.PAPER -> R.mipmap.ic_launcher_paper
            LauncherIcon.PIXEL -> R.mipmap.ic_launcher_pixel
            LauncherIcon.SUNSET -> R.mipmap.ic_launcher_sunset
            LauncherIcon.AURORA -> R.mipmap.ic_launcher_aurora
            LauncherIcon.GOLD -> R.mipmap.ic_launcher_gold
            LauncherIcon.MONET -> R.mipmap.ic_launcher_monet
        }
}
