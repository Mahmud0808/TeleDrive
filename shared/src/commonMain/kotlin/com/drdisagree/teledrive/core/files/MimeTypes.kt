package com.drdisagree.teledrive.core.files

object MimeTypes {

    const val GENERIC = "application/octet-stream"
    const val PLAIN_TEXT = "text/plain"
    const val TRANSPORT_STREAM = "video/mp2t"

    val byExtension: Map<String, String> = mapOf(
        "ts" to TRANSPORT_STREAM,
        "m2ts" to TRANSPORT_STREAM,
        "mts" to TRANSPORT_STREAM,
        "m2t" to TRANSPORT_STREAM,
        "avi" to "video/x-msvideo",
        "wmv" to "video/x-ms-wmv",
        "flv" to "video/x-flv",
        "f4v" to "video/x-f4v",
        "asf" to "video/x-ms-asf",
        "vob" to "video/mpeg",
        "3gp" to "video/3gpp",
        "3g2" to "video/3gpp2",
        "mkv" to "video/x-matroska",
        "mka" to "audio/x-matroska",
        "wma" to "audio/x-ms-wma",
        "amr" to "audio/amr",
        "mid" to "audio/midi",
        "midi" to "audio/midi",
        "aif" to "audio/aiff",
        "aiff" to "audio/aiff",
        "m4b" to "audio/mp4",
        "flac" to "audio/flac",
        "opus" to "audio/opus",
        "7z" to "application/x-7z-compressed",
        "rar" to "application/vnd.rar",
        "gl" to PLAIN_TEXT,
        "dl" to PLAIN_TEXT,
        "csd" to PLAIN_TEXT,
        "orc" to PLAIN_TEXT,
        "sco" to PLAIN_TEXT,
        "md" to "text/markdown",
        "json" to "application/json",
        "yml" to "application/yaml",
        "yaml" to "application/yaml",
        "heic" to "image/heic",
        "heif" to "image/heif",
        "apk" to "application/vnd.android.package-archive"
    )

    fun fromFileName(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        if (extension.isEmpty()) return GENERIC
        return byExtension[extension] ?: platformMimeTypeFromExtension(extension) ?: GENERIC
    }

    fun effective(mimeType: String?, fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        if (byExtension[extension] == PLAIN_TEXT) return PLAIN_TEXT

        return mimeType?.takeIf { it.isNotBlank() && it != GENERIC } ?: fromFileName(fileName)
    }

    fun isImage(mimeType: String): Boolean = mimeType.startsWith("image/")

    fun isVideo(mimeType: String): Boolean = mimeType.startsWith("video/")

    fun isAudio(mimeType: String): Boolean = mimeType.startsWith("audio/")

    fun isPdf(mimeType: String): Boolean = mimeType == "application/pdf"

    fun isMarkdown(mimeType: String): Boolean = mimeType == "text/markdown"

    fun isApk(mimeType: String, fileName: String? = null): Boolean =
        mimeType == "application/vnd.android.package-archive" ||
                fileName?.lowercase()?.endsWith(".apk") == true

    fun isText(mimeType: String): Boolean =
        mimeType.startsWith("text/") ||
                mimeType == "application/json" ||
                mimeType == "application/xml" ||
                mimeType == "application/yaml"

    private val textExtensions = setOf(
        "txt", "text", "md", "markdown", "log", "ini", "conf", "cfg", "toml", "env", "properties",
        "json", "jsonc", "xml", "yaml", "yml", "html", "htm", "css", "scss", "less", "js", "mjs",
        "cjs", "jsx", "tsx", "dart", "py", "java", "kt", "kts", "swift", "c", "h", "cpp", "hpp",
        "cc", "cs", "go", "rs", "rb", "php", "sh", "bash", "zsh", "fish", "bat", "cmd", "ps1",
        "sql", "srt", "vtt", "ass", "gradle", "lua", "r", "tex", "pl", "scala", "groovy", "vue",
        "svelte", "proto", "graphql", "gql", "dockerfile", "makefile", "cmake", "nfo", "diff", "patch"
    )

    fun isTextName(fileName: String): Boolean =
        fileName.substringAfterLast('.', "").lowercase() in textExtensions ||
                fileName.lowercase() in setOf("dockerfile", "makefile", "license", "readme")

    fun isArchive(mimeType: String): Boolean = mimeType in setOf(
        "application/zip",
        "application/x-7z-compressed",
        "application/vnd.rar",
        "application/x-tar",
        "application/gzip"
    )
}
