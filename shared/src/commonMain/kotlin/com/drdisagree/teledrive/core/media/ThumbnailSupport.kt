package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.files.MimeTypes

object ThumbnailSupport {

    private val EMBEDDED_PREVIEW_EXTENSIONS = setOf(
        "epub",
        "docx", "docm", "dotx", "xlsx", "xlsm", "xltx", "pptx", "pptm", "ppsx", "potx",
        "odt", "ods", "odp", "odg", "ott", "ots", "otp"
    )

    fun supports(fileName: String, mimeType: String): Boolean =
        MimeTypes.isImage(mimeType) ||
                MimeTypes.isVideo(mimeType) ||
                MimeTypes.isAudio(mimeType) ||
                MimeTypes.isPdf(mimeType) ||
                MimeTypes.isText(mimeType) ||
                MimeTypes.isApk(mimeType, fileName) ||
                hasEmbeddedPreview(fileName)

    fun hasEmbeddedPreview(fileName: String): Boolean =
        fileName.substringAfterLast('.', "").lowercase() in EMBEDDED_PREVIEW_EXTENSIONS
}
