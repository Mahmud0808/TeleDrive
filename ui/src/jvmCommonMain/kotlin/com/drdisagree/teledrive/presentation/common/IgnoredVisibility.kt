package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.IgnoredFile
import java.io.File

/** Presentation only: never delete records or change the backup scan/ignore list. */
internal fun DriveFile.isIgnoredBy(entries: List<IgnoredFile>): Boolean =
    entries.any { it.matches(localPath.orEmpty(), name, sizeBytes) }

/** Hide only a positively missing local-only ignored file when its parent is accessible. */
internal fun DriveFile.hideMissingIgnored(entries: List<IgnoredFile>): Boolean {
    if (hasRemoteCopy || localPath == null || !isIgnoredBy(entries)) return false
    return runCatching {
        val file = File(localPath)
        val parent = file.parentFile
        parent != null && parent.isDirectory && parent.canRead() && !file.exists()
    }.getOrDefault(false)
}
