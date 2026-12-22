package com.drdisagree.teledrive.domain.model

enum class FileCategory {
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    BOOK,
    ARCHIVE,
    APP,
    OTHER;

    companion object {
        private val appExtensions = setOf(
            "apk", "aab", "apks", "apkm", "xapk", "obb", "ipa",
            "exe", "msi", "msix", "msixbundle", "appx", "appxbundle",
            "dmg", "pkg", "deb", "rpm", "appimage", "flatpak", "snap"
        )

        private val bookExtensions = setOf(
            "epub", "mobi", "azw", "azw3", "kfx", "fb2", "djvu", "cbz", "cbr", "cb7"
        )

        private val archiveExtensions = setOf(
            "zip", "7z", "rar", "tar", "gz", "tgz", "bz2", "tbz2", "xz", "txz",
            "zst", "lz", "lzma", "lz4", "cab", "iso", "img", "wim"
        )

        private val documentExtensions = setOf(
            "pdf", "doc", "docx", "odt", "rtf", "xls", "xlsx", "ods", "csv",
            "ppt", "pptx", "odp", "pages", "numbers"
        )

        private val appMimeTypes = setOf(
            "application/vnd.android.package-archive",
            "application/vnd.android.obb",
            "application/x-msdownload",
            "application/x-msi",
            "application/x-ms-installer",
            "application/x-apple-diskimage",
            "application/vnd.debian.binary-package",
            "application/x-debian-package",
            "application/x-rpm",
            "application/x-redhat-package-manager",
            "application/vnd.appimage",
            "application/x-executable"
        )

        private val bookMimeTypes = setOf(
            "application/epub+zip",
            "application/x-mobipocket-ebook",
            "application/vnd.amazon.ebook",
            "application/x-fictionbook+xml",
            "image/vnd.djvu",
            "application/vnd.comicbook+zip",
            "application/vnd.comicbook-rar"
        )

        private val archiveMimeTypes = setOf(
            "application/zip",
            "application/x-zip-compressed",
            "application/x-7z-compressed",
            "application/vnd.rar",
            "application/x-rar-compressed",
            "application/x-tar",
            "application/gzip",
            "application/x-gzip",
            "application/x-bzip2",
            "application/x-xz",
            "application/zstd",
            "application/x-lzip",
            "application/x-lzma",
            "application/vnd.ms-cab-compressed",
            "application/x-iso9660-image"
        )

        private val documentMimeTypes = setOf(
            "application/pdf",
            "application/msword",
            "application/rtf",
            "application/vnd.ms-excel",
            "application/vnd.ms-powerpoint"
        )

        fun fromMimeType(mimeType: String, fileName: String? = null): FileCategory {
            val extension = fileName
                ?.substringAfterLast('.', "")
                ?.lowercase()
                .orEmpty()

            return when {
                extension in appExtensions || mimeType in appMimeTypes -> APP
                extension in bookExtensions || mimeType in bookMimeTypes -> BOOK
                mimeType.startsWith("image/") -> IMAGE
                mimeType.startsWith("video/") -> VIDEO
                mimeType.startsWith("audio/") -> AUDIO
                extension in archiveExtensions || mimeType in archiveMimeTypes -> ARCHIVE
                extension in documentExtensions ||
                        mimeType in documentMimeTypes ||
                        mimeType.startsWith("text/") ||
                        mimeType.contains("document") ||
                        mimeType.contains("spreadsheet") ||
                        mimeType.contains("presentation") -> DOCUMENT

                else -> OTHER
            }
        }
    }
}
