package com.drdisagree.teledrive.core.transfer

import android.content.Context
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.data.local.dao.BackupDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.BackupSessionEntity
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

class NotifyingBackupSessionTracker(
    transferDao: TransferDao,
    backupDao: BackupDao,
    private val settingsRepository: SettingsRepository,
    private val appNotifications: AppNotifications,
    private val driveLabels: DriveLabels,
    private val context: Context
) : CountingBackupSessionTracker(transferDao, backupDao) {

    override suspend fun onSessionSettled(session: BackupSessionEntity, counts: BackupSessionCounts) {
        if (!settingsRepository.preferences.first().backupNotifications) return

        appNotifications.notifyBackupResult(
            title = driveLabels.titled(
                context.getString(R.string.notification_backup_complete),
                session.chatId
            ),
            message = context.getString(
                R.string.notification_backup_summary,
                counts.completedFiles,
                counts.totalFiles
            ),
            chatId = session.chatId
        )
    }
}
