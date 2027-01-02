package com.drdisagree.teledrive.core.files

import java.io.File

object FileCopyReplacer {

    fun isInside(root: File, path: String): Boolean =
        File(path).normalize().startsWith(root.normalize())

    /**
     * Gives [savedPath] the name [previousPath] was holding. Only a copy inside [root] is deleted, so
     * originals kept elsewhere on the device stay.
     */
    fun replace(root: File, previousPath: String, savedPath: String, fileName: String): String {
        val previous = File(previousPath).normalize()
        val saved = File(savedPath)
        val replaceable = saved.isFile && previous != saved.normalize() &&
                isInside(root, previousPath)
        if (!replaceable || !previous.delete()) return savedPath

        val name = FileNameUtils.uniqueName(FileNameUtils.sanitize(fileName)) { candidate ->
            candidate != saved.name && saved.resolveSibling(candidate).exists()
        }
        val target = saved.resolveSibling(name)
        return if (saved.renameTo(target)) target.path else savedPath
    }
}
