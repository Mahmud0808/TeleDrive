package com.drdisagree.teledrive.core.files

object DriveFolderMapper {

    private val DRIVE_LETTER = Regex("^[A-Za-z]:(/|$)")

    private val VOLUME_ROOTS = listOf(
        "/storage/" to 1,
        "/Volumes/" to 0,
        "/run/media/" to 1,
        "/media/" to 1,
        "/mnt/" to 0
    )

    private const val DRIVE_PREFIX = "Drive "

    fun relativeFolder(absolutePath: String, primaryRoot: String?): String {
        val path = normalize(absolutePath)
        val windows = DRIVE_LETTER.containsMatchIn(path)
        val root = primaryRoot?.let(::normalize)?.takeIf { it.isNotEmpty() }

        if (root != null) {
            if (path.equals(root, ignoreCase = windows)) return ""
            if (path.startsWith("$root/", ignoreCase = windows)) {
                return path.substring(root.length + 1)
            }
        }

        if (windows) {
            val rest = path.substring(2).trimStart('/')
            val disk = "$DRIVE_PREFIX${path[0].uppercaseChar()}"
            return if (rest.isEmpty()) disk else "$disk/$rest"
        }

        if (path.startsWith("//")) return dropSegments(path.removePrefix("//"), 1)
        for ((prefix, depth) in VOLUME_ROOTS) {
            if (path.startsWith(prefix)) return dropSegments(path.removePrefix(prefix), depth)
        }

        return path.trimStart('/')
    }

    fun isInside(path: String, folder: String): Boolean {
        val target = normalize(path)
        val root = normalize(folder)
        val windows = DRIVE_LETTER.containsMatchIn(root)
        return target.equals(root, ignoreCase = windows) ||
                target.startsWith("$root/", ignoreCase = windows)
    }

    private fun normalize(path: String): String = path.replace('\\', '/').trimEnd('/')

    private fun dropSegments(rest: String, count: Int): String {
        var remaining = rest
        repeat(count) {
            val separator = remaining.indexOf('/')
            if (separator < 0) return ""
            remaining = remaining.substring(separator + 1)
        }
        return remaining
    }
}
