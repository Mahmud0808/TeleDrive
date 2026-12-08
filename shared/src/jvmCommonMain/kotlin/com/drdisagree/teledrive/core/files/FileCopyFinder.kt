package com.drdisagree.teledrive.core.files

import java.io.File

object FileCopyFinder {

    fun find(directory: File, fileName: String, sizeBytes: Long, contentHash: String): String? =
        directory.listFiles().orEmpty()
            .filter { it.isFile && it.length() == sizeBytes && FileNameUtils.isCopyOf(it.name, fileName) }
            .sortedBy { it.name.length }
            .firstOrNull { Hashing.sha256(it) == contentHash }
            ?.absolutePath
}
