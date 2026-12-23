package com.drdisagree.teledrive.core.transfer

interface BackupIssueNotifier {

    suspend fun foldersUnreadable(chatId: Long)

    fun foldersReadable(chatId: Long)
}
