package com.drdisagree.teledrive.core.update

sealed interface UpdateDownloadResult {
    data class Success(val filePath: String) : UpdateDownloadResult
    data class Failure(val reason: UpdateFailure) : UpdateDownloadResult
}
