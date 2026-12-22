package com.drdisagree.teledrive.presentation.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidImageClipboard(private val context: Context) : ImageClipboard {

    override val confirmsCopy: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    override suspend fun copy(path: String, mimeType: String): Boolean = runCatching {
        val copy = withContext(Dispatchers.IO) {
            val source = File(path)
            val folder = File(context.cacheDir, CLIP_FOLDER).apply {
                deleteRecursively()
                mkdirs()
            }

            val target = File(folder, "image.${source.extension.ifBlank { "jpg" }}")
            source.copyTo(target, overwrite = true)
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val clip = ClipData(copy.name, arrayOf(mimeType), ClipData.Item(uri))

        clipboard.setPrimaryClip(clip)
        true
    }.getOrDefault(false)

    private companion object {
        const val CLIP_FOLDER = "clipboard"
    }
}
