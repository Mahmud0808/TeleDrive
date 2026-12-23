package com.drdisagree.teledrive.desktop.transfer

import com.drdisagree.teledrive.core.transfer.BackupIssueNotifier

class DesktopBackupIssueNotifier : BackupIssueNotifier {

    override suspend fun foldersUnreadable(chatId: Long) = Unit

    override fun foldersReadable(chatId: Long) = Unit
}
