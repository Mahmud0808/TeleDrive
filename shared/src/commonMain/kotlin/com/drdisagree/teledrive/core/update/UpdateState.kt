package com.drdisagree.teledrive.core.update

sealed interface UpdateState {
    data object Available : UpdateState
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : UpdateState
    data class Ready(val filePath: String) : UpdateState
    data class Failed(val reason: UpdateFailure) : UpdateState
}
