package com.drdisagree.teledrive.presentation.downloads

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.DriveFile

data class DownloadConflict(
    val existing: List<DriveFile>,
    val ids: List<String>,
    val onQueued: (List<AppResult<String>>) -> Unit
)
