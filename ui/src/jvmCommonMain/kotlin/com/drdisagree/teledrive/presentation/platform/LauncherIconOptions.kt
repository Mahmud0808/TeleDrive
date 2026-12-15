package com.drdisagree.teledrive.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.domain.model.LauncherIcon
import org.jetbrains.compose.resources.StringResource

interface LauncherIconOptions {

    val icons: List<LauncherIcon>

    val note: StringResource

    val exportsIcon: Boolean get() = false

    @Composable
    fun Preview(icon: LauncherIcon, modifier: Modifier)

    fun exportIcon(icon: LauncherIcon) = Unit
}

val LocalLauncherIconOptions = staticCompositionLocalOf<LauncherIconOptions?> { null }
