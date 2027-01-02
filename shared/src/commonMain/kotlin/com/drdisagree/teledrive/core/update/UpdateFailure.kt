package com.drdisagree.teledrive.core.update

sealed interface UpdateFailure {
    data object Offline : UpdateFailure
    data class InsufficientSpace(val requiredBytes: Long, val availableBytes: Long) : UpdateFailure
    data object VerificationFailed : UpdateFailure
    data object DownloadFailed : UpdateFailure
    data object InstallFailed : UpdateFailure
}
