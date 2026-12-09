package com.drdisagree.teledrive.core.telegram

import java.util.Base64

object RemoteFileIdFormat {

    fun version(remoteFileId: String): Int? = runCatching {
        Base64.getUrlDecoder().decode(remoteFileId).lastOrNull()?.toInt()?.and(0xFF)
    }.getOrNull()

    fun sameFormat(first: String?, second: String?): Boolean =
        first != null && second != null && version(first) == version(second)
}
