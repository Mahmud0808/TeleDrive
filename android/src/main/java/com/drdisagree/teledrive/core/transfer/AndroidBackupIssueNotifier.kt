package com.drdisagree.teledrive.core.transfer

import android.content.Context
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.first

class AndroidBackupIssueNotifier(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val appNotifications: AppNotifications,
    private val driveLabels: DriveLabels
) : BackupIssueNotifier {

    private val reported = ConcurrentHashMap.newKeySet<Long>()

    override suspend fun foldersUnreadable(chatId: Long) {
        if (!settingsRepository.preferences.first().failureNotifications) return
        if (!reported.add(chatId)) return

        appNotifications.notifyBackupIssue(
            title = driveLabels.titled(context.getString(R.string.notification_backup_failed), chatId),
            message = context.getString(R.string.notification_backup_folders_unreadable),
            chatId = chatId
        )
    }

    override fun foldersReadable(chatId: Long) {
        reported.remove(chatId)
        appNotifications.cancelForDrive(AppNotifications.NOTIFICATION_ID_BACKUP_ISSUE, chatId)
    }
}
