package com.drdisagree.teledrive.presentation.home

import com.drdisagree.teledrive.domain.model.BackupSession

internal fun List<BackupSession>.ofDrive(chatId: Long?): BackupSession? =
    firstOrNull { it.chatId == chatId } ?: firstOrNull { it.chatId == null }
