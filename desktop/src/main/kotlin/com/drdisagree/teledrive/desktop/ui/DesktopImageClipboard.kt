package com.drdisagree.teledrive.desktop.ui

import com.drdisagree.teledrive.presentation.platform.ImageClipboard
import java.awt.Toolkit
import java.io.File
import javax.imageio.ImageIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DesktopImageClipboard : ImageClipboard {

    override val confirmsCopy: Boolean = false

    override suspend fun copy(path: String, mimeType: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val image = ImageIO.read(File(path)) ?: return@runCatching false
            Toolkit.getDefaultToolkit().systemClipboard.setContents(ImageSelection(image), null)
            true
        }.getOrDefault(false)
    }
}
