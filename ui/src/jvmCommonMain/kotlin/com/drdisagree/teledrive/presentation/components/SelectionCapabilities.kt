package com.drdisagree.teledrive.presentation.components

import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.common.TelegramMessageLink

data class SelectionCapabilities(
    val canUpload: Boolean = false,
    val canDownload: Boolean = false,
    val canFreeUpSpace: Boolean = false,
    val anyNotAvailableOffline: Boolean = false,
    val anyUnfavorited: Boolean = false,
    val canEditNote: Boolean = false,
    val soleLocalPath: String? = null,
    val soleFolderId: String? = null,
    val soleTelegramLink: TelegramMessageLink? = null
) {
    companion object {
        fun of(files: List<DriveFile>): SelectionCapabilities = SelectionCapabilities(
            canUpload = files.any { !it.hasRemoteCopy },
            canDownload = files.any { it.hasRemoteCopy },
            canFreeUpSpace = files.any { it.hasRemoteCopy && it.hasLocalCopy },
            anyNotAvailableOffline = files.any { !it.isAvailableOffline },
            anyUnfavorited = files.any { !it.isFavorite },
            canEditNote = files.singleOrNull()?.let { MimeTypes.isText(it.mimeType) } == true,
            soleLocalPath = files.singleOrNull()?.localPath,
            soleFolderId = files.singleOrNull()?.takeUnless { it.isArchived }?.folderId,
            soleTelegramLink = files.singleOrNull()?.let(TelegramMessageLink::of)
        )
    }
}
