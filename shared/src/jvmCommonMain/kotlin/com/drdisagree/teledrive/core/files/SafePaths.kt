package com.drdisagree.teledrive.core.files

import java.io.File

object SafePaths {

    fun child(directory: File, name: String): File =
        inside(directory, File(directory, FileNameUtils.sanitize(name)))

    fun folder(root: File, folderPath: String?): File {
        val path = FileNameUtils.sanitizePath(folderPath.orEmpty())
        return if (path.isEmpty()) root else inside(root, File(root, path))
    }

    private fun inside(root: File, target: File): File {
        require(target.normalize().startsWith(root.normalize())) { "The path leaves its folder" }
        return target
    }
}
