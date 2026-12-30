package com.drdisagree.teledrive.presentation.downloads

import com.drdisagree.teledrive.core.common.AppResult

data class DownloadConflict(
    val names: List<String>,
    val ids: List<String>,
    val onQueued: (List<AppResult<String>>) -> Unit
)
