package com.drdisagree.teledrive.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.desktop.BuildInfo
import com.drdisagree.teledrive.desktop.files.DesktopFileRevealer
import com.drdisagree.teledrive.desktop.files.DesktopStandardFolderPaths
import com.drdisagree.teledrive.presentation.platform.DeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.DeviceOwnerGate
import com.drdisagree.teledrive.presentation.platform.FilePicker
import com.drdisagree.teledrive.presentation.platform.FileSharer
import com.drdisagree.teledrive.presentation.platform.FolderPicker
import com.drdisagree.teledrive.presentation.platform.ImagePicker
import com.drdisagree.teledrive.presentation.platform.LocalAppIcon
import com.drdisagree.teledrive.presentation.platform.LocalAppVersion
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalDeviceOwnerGate
import com.drdisagree.teledrive.presentation.platform.LocalDownloadLocationConfigurable
import com.drdisagree.teledrive.presentation.platform.LocalFilePicker
import com.drdisagree.teledrive.presentation.platform.LocalFileRevealer
import com.drdisagree.teledrive.presentation.platform.LocalFileSharer
import com.drdisagree.teledrive.presentation.platform.LocalImageClipboard
import com.drdisagree.teledrive.presentation.platform.LocalFolderPicker
import com.drdisagree.teledrive.presentation.platform.LocalImagePicker
import com.drdisagree.teledrive.presentation.platform.LocalLauncherIconOptions
import com.drdisagree.teledrive.presentation.platform.LocalMultiFilePicker
import com.drdisagree.teledrive.presentation.platform.LocalPermissionRequester
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.LocalPlatformScreens
import com.drdisagree.teledrive.presentation.platform.LocalStandardFolders
import com.drdisagree.teledrive.presentation.platform.LocalSystemScreens
import com.drdisagree.teledrive.presentation.platform.LocalTelegramLinkOpener
import com.drdisagree.teledrive.presentation.platform.LocalUrlOpener
import com.drdisagree.teledrive.presentation.platform.MultiFilePicker
import com.drdisagree.teledrive.presentation.platform.PermissionRequester
import com.drdisagree.teledrive.presentation.platform.PickResult
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.StandardFolderOption
import com.drdisagree.teledrive.presentation.platform.SystemScreens
import com.drdisagree.teledrive.presentation.platform.UrlOpener
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.backup_folder_documents
import com.drdisagree.teledrive.resources.backup_folder_downloads
import com.drdisagree.teledrive.resources.backup_folder_pictures
import com.drdisagree.teledrive.resources.common_category_videos
import com.drdisagree.teledrive.resources.ic_launcher
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.URI
import javax.swing.JFileChooser
import kotlin.concurrent.thread
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

@Composable
fun ProvideDesktopPlatformActions(content: @Composable () -> Unit) {
    val capabilities = koinInject<PlatformCapabilities>()
    val folderPaths = koinInject<DesktopStandardFolderPaths>()

    val standardFolders = remember(folderPaths) {
        listOfNotNull(
            folderPaths.pictures?.let { StandardFolderOption(Res.string.backup_folder_pictures, it) },
            folderPaths.movies?.let { StandardFolderOption(Res.string.common_category_videos, it) },
            folderPaths.documents?.let {
                StandardFolderOption(Res.string.backup_folder_documents, it)
            },
            folderPaths.downloads?.let {
                StandardFolderOption(Res.string.backup_folder_downloads, it)
            }
        )
    }

    val urlOpener = remember {
        UrlOpener { url ->
            runCatching { Desktop.getDesktop().browse(URI(url)) }
        }
    }

    val folderPicker = remember {
        FolderPicker { onPicked ->
            thread {
                val chooser = JFileChooser().apply {
                    fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                }

                val result = if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                    PickResult.Picked(chooser.selectedFile.absolutePath)
                } else {
                    PickResult.Canceled
                }

                onPicked(result)
            }
        }
    }

    val filePicker = remember {
        FilePicker { onPicked ->
            thread {
                val dialog = FileDialog(null as Frame?, "", FileDialog.LOAD)
                dialog.isVisible = true

                val file = dialog.file
                val result = if (file == null) {
                    PickResult.Canceled
                } else {
                    PickResult.Picked(File(dialog.directory, file).absolutePath)
                }

                onPicked(result)
            }
        }
    }

    val imagePicker = remember {
        ImagePicker { onPicked ->
            thread {
                val dialog = FileDialog(null as Frame?, "", FileDialog.LOAD)
                dialog.file = IMAGE_EXTENSIONS.joinToString(";") { "*.$it" }
                dialog.setFilenameFilter { _, name ->
                    name.substringAfterLast('.', "").lowercase() in IMAGE_EXTENSIONS
                }
                dialog.isVisible = true

                val file = dialog.file
                val result = if (file == null) {
                    PickResult.Canceled
                } else {
                    PickResult.Picked(File(dialog.directory, file).absolutePath)
                }

                onPicked(result)
            }
        }
    }

    val multiFilePicker = remember {
        MultiFilePicker { onPicked ->
            thread {
                val dialog = FileDialog(null as Frame?, "", FileDialog.LOAD)
                dialog.isMultipleMode = true
                dialog.isVisible = true
                onPicked(dialog.files.orEmpty().map { it.absolutePath })
            }
        }
    }

    val fileSharer = remember {
        FileSharer { paths, _, _ ->
            paths.firstOrNull()?.let { path ->
                runCatching {
                    Desktop.getDesktop().open(File(path).parentFile)
                }
            }
        }
    }

    val imageClipboard = remember { DesktopImageClipboard() }

    val deleteConsentLauncher = remember {
        DeleteConsentLauncher { _, onResult -> onResult(true) }
    }

    val fileRevealer = remember { DesktopFileRevealer() }
    val telegramLinkOpener = remember { DesktopTelegramLinkOpener() }

    val permissionRequester = remember {
        PermissionRequester { _, onDone -> onDone() }
    }

    val systemScreens = remember {
        object : SystemScreens {
            override fun openAppSettings() = Unit

            override fun openAllFilesAccess() = Unit

            override fun openBatteryOptimization() = Unit
        }
    }

    val deviceOwnerGate = remember {
        DeviceOwnerGate { _, _, _, onConfirmed -> onConfirmed() }
    }

    val appIcon: @Composable (Modifier) -> Unit = { modifier ->
        Image(
            painter = painterResource(Res.drawable.ic_launcher),
            contentDescription = null,
            modifier = modifier
        )
    }

    CompositionLocalProvider(
        LocalAppIcon provides appIcon,
        LocalStandardFolders provides standardFolders,
        LocalUrlOpener provides urlOpener,
        LocalTelegramLinkOpener provides telegramLinkOpener,
        LocalFolderPicker provides folderPicker,
        LocalFilePicker provides filePicker,
        LocalImagePicker provides imagePicker,
        LocalMultiFilePicker provides multiFilePicker,
        LocalFileSharer provides fileSharer,
        LocalImageClipboard provides imageClipboard,
        LocalDeleteConsentLauncher provides deleteConsentLauncher,
        LocalPermissionRequester provides permissionRequester,
        LocalSystemScreens provides systemScreens,
        LocalDeviceOwnerGate provides deviceOwnerGate,
        LocalAppVersion provides BuildInfo.VERSION,
        LocalDownloadLocationConfigurable provides true,
        LocalPlatformScreens provides DesktopPlatformScreens,
        LocalFileRevealer provides fileRevealer,
        LocalPlatformCapabilities provides capabilities,
        LocalLauncherIconOptions provides DesktopLauncherIconOptions,
        content = content
    )
}

private val IMAGE_EXTENSIONS = listOf("jpg", "jpeg", "png", "gif", "bmp")
