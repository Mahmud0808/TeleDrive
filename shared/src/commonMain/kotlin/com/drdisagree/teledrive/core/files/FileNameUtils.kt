package com.drdisagree.teledrive.core.files

object FileNameUtils {

    private val invalidChars = Regex("[\\\\/:*?\"<>|\\x00-\\x1F]")

    private val onlyDots = Regex("[. ]+")

    fun sanitize(name: String): String {
        val cleaned = invalidChars.replace(name.trim(), "_").take(255).ifEmpty { "unnamed" }
        return if (onlyDots.matches(cleaned)) "_".repeat(cleaned.length) else cleaned
    }

    fun sanitizePath(path: String): String =
        path.split('/').filter { it.isNotBlank() }.joinToString("/", transform = ::sanitize)

    fun fitBytes(name: String, maxBytes: Int): String {
        if (name.encodeToByteArray().size <= maxBytes) return name

        val ext = extensionOf(name)
        val suffix = if (ext.isNotEmpty() && ext.length <= MAX_KEPT_EXTENSION) ".$ext" else ""
        val base = if (suffix.isEmpty()) name else baseNameOf(name)
        val budget = maxBytes - suffix.encodeToByteArray().size

        val kept = StringBuilder()
        var used = 0
        var index = 0
        while (index < base.length) {
            val end = if (base[index].isHighSurrogate() && index + 1 < base.length) index + 2 else index + 1
            val bytes = base.substring(index, end).encodeToByteArray().size
            if (used + bytes > budget) break
            kept.append(base, index, end)
            used += bytes
            index = end
        }

        return kept.toString() + suffix
    }

    fun extensionOf(name: String): String = name.substringAfterLast('.', "")

    fun baseNameOf(name: String): String = name.substringBeforeLast('.', name)

    /** Produces "name (1).ext", "name (2).ext", ... until [exists] returns false. */
    fun uniqueName(desired: String, exists: (String) -> Boolean): String {
        if (!exists(desired)) return desired

        val base = baseNameOf(desired)
        val ext = extensionOf(desired)
        var index = 1
        while (true) {
            val candidate = if (ext.isEmpty()) "$base ($index)" else "$base ($index).$ext"
            if (!exists(candidate)) return candidate
            index++
        }
    }

    fun isCopyOf(name: String, desired: String): Boolean {
        if (name == desired) return true

        val base = baseNameOf(desired)
        val ext = extensionOf(desired)
        val suffix = if (ext.isEmpty()) ")" else ").$ext"
        if (!name.startsWith("$base (") || !name.endsWith(suffix)) return false

        val start = base.length + 2
        val end = name.length - suffix.length
        if (start >= end) return false

        return name.substring(start, end).all { it.isDigit() }
    }

    private const val MAX_KEPT_EXTENSION = 16
}
