package com.drdisagree.teledrive.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.domain.model.LauncherIcon
import com.drdisagree.teledrive.presentation.platform.LauncherIconOptions
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.settings_app_icon_note_desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getDrawableResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.jetbrains.compose.resources.painterResource

object DesktopLauncherIconOptions : LauncherIconOptions {

    override val icons: List<LauncherIcon> = DesktopLauncherIcons

    override val note: StringResource = Res.string.settings_app_icon_note_desktop

    override val exportsIcon: Boolean = true

    @Composable
    override fun Preview(icon: LauncherIcon, modifier: Modifier) {
        Image(
            painter = painterResource(icon.drawable),
            contentDescription = null,
            modifier = modifier
        )
    }

    override fun exportIcon(icon: LauncherIcon) {
        thread {
            val extension = IconFileEncoder.extensionFor(System.getProperty("os.name").orEmpty())
            val dialog = FileDialog(null as Frame?, "", FileDialog.SAVE)
            dialog.file = "TeleDrive.$extension"
            dialog.isVisible = true

            val name = dialog.file ?: return@thread
            val target = File(
                dialog.directory,
                if (name.endsWith(".$extension", ignoreCase = true)) name else "$name.$extension"
            )

            runCatching {
                val bytes = runBlocking {
                    getDrawableResourceBytes(getSystemResourceEnvironment(), icon.drawable)
                }

                val source = ImageIO.read(ByteArrayInputStream(bytes))
                target.writeBytes(IconFileEncoder.encode(source, extension))
            }.onFailure { SafeLog.w(TAG, "Icon export failed", it) }
        }
    }

    private const val TAG = "DesktopLauncherIconOptions"
}
