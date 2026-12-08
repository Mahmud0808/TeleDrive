package com.drdisagree.teledrive.presentation.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.FileNameUtils
import java.io.File

/**
 * FileProvider only answers for the roots declared in file_paths.xml. A file the app keeps in
 * place on a removable volume, or any other path outside those roots, made getUriForFile throw
 * and crashed Share / "open with". Staging a copy in the share cache keeps the action working
 * without widening the provider again.
 */
fun shareableUri(context: Context, file: File): Uri? {
    if (!file.isFile) return null
    val authority = "${context.packageName}.fileprovider"
    runCatching { FileProvider.getUriForFile(context, authority, file) }
        .getOrNull()
        ?.let { return it }
    SafeLog.d(TAG, "File is outside the shared roots; staging a copy to share")
    return runCatching {
        val directory = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }
        val target = File(directory, FileNameUtils.sanitize(file.name))
        if (!target.isFile || target.length() != file.length()) {
            file.copyTo(target, overwrite = true)
        }
        FileProvider.getUriForFile(context, authority, target)
    }.onFailure { SafeLog.w(TAG, "Could not prepare a shareable copy", it) }.getOrNull()
}

/**
 * Files only in Telegram cannot be shared, so callers filter first and tell the user what is
 * missing.
 */
fun shareLocalFiles(
    context: Context,
    paths: List<String>,
    mimeType: String,
    chooserTitle: String
) {
    if (paths.isEmpty()) return
    val uris = paths.mapNotNull { path -> shareableUri(context, File(path)) }
    if (uris.isEmpty()) return
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uris.first())
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
    }
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(
        Intent.createChooser(intent, chooserTitle)
    )
}

private const val TAG = "ShareFiles"

/** Must stay in sync with the cache roots declared in file_paths.xml. */
private const val SHARE_DIR = "share-tmp"
