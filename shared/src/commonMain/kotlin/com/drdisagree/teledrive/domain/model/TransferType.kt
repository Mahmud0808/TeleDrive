package com.drdisagree.teledrive.domain.model

enum class TransferType {
    UPLOAD,
    DOWNLOAD,
    BACKUP,
    RESTORE,
    REPLACE;

    val isIncoming: Boolean
        get() = this == DOWNLOAD || this == RESTORE || this == REPLACE
}
