package com.drdisagree.teledrive.desktop.ui

import com.drdisagree.teledrive.desktop.media.ExifOrientation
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
            val file = File(path)
            val stored = ImageIO.read(file) ?: return@runCatching false
            val image = ExifOrientation.apply(stored, ExifOrientation.of(file))
            Toolkit.getDefaultToolkit().systemClipboard.setContents(ImageSelection(image), null)
            true
        }.getOrDefault(false)
    }
}
