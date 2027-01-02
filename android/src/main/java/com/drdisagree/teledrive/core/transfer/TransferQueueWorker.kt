package com.drdisagree.teledrive.core.transfer

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.telegram.TelegramSession
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.presentation.common.Formatters
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Expedited with a dataSync foreground service, so long transfers survive app death. */
class TransferQueueWorker(
    appContext: Context,
    params: WorkerParameters,
    private val drainer: TransferQueueDrainer,
    private val settingsRepository: SettingsRepository,
    private val appNotifications: AppNotifications,
    private val transferDao: TransferDao,
    private val driveLabels: DriveLabels,
    private val telegramSession: TelegramSession
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!drainer.hasRunnableWork()) return Result.success()
        if (!telegramSession.ensureReady()) return Result.retry()

        appNotifications.createChannels()
        runCatching { setForeground(getForegroundInfo()) }

        val result = stoppableScope {
            val progress = launch { showProgress() }

            drainer.drain(
                isStopped = { isStopped },
                onTerminalFailure = { transfer ->
                    if (settingsRepository.preferences.first().failureNotifications) {
                        appNotifications.notifyFailure(
                            title = driveLabels.titled(failureTitleOf(transfer.type), transfer.chatId),
                            message = transfer.displayName,
                            chatId = transfer.chatId
                        )
                    }
                }
            ).also { progress.cancel() }
        }

        return when (result) {
            TransferDrainResult.COMPLETED -> Result.success()
            TransferDrainResult.INTERRUPTED -> Result.retry()
        }
    }

    private suspend fun <T> stoppableScope(block: suspend CoroutineScope.() -> T): T = try {
        coroutineScope(block)
    } catch (e: CancellationException) {
        val reason = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) stopReason else null
        SafeLog.w(TAG, "Android stopped the transfers, reason=$reason")
        throw e
    }

    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(
        baseNotification()
            .setContentTitle(applicationContext.getString(R.string.notification_transfers_active))
            .setProgress(0, 0, true)
            .build()
    )

    private suspend fun showProgress() {
        val tracker = DriveProgressTracker()
        var separate = emptySet<Long?>()

        try {
            transferDao.observeActive(PROGRESS_ROW_LIMIT, null).conflate().collect { active ->
                val drives = tracker.update(
                    active = active,
                    openChatId = settingsRepository.preferences.first().storageChatId
                )

                drives.firstOrNull()?.let { drive ->
                    val notification = progressNotification(drive).build()
                    runCatching { setForeground(foregroundInfo(notification)) }
                }

                val others = drives.drop(1)
                others.forEach { drive ->
                    appNotifications.notifyDriveProgress(
                        chatId = drive.chatId,
                        notification = progressNotification(drive)
                            .setTimeoutAfter(STALE_PROGRESS_MS)
                            .build()
                    )
                }

                val current = others.mapTo(HashSet()) { it.chatId }
                (separate - current).forEach(::cancelDriveProgress)
                separate = current

                delay(PROGRESS_INTERVAL_MS.milliseconds)
            }
        } finally {
            separate.forEach(::cancelDriveProgress)
        }
    }

    private fun cancelDriveProgress(chatId: Long?) {
        appNotifications.cancelForDrive(AppNotifications.NOTIFICATION_ID_DRIVE_PROGRESS, chatId)
    }

    private suspend fun progressNotification(drive: DriveTransferProgress): NotificationCompat.Builder {
        val text = if (drive.runningCount > 1) {
            applicationContext.getString(
                R.string.notification_transfer_and_more, drive.currentName, drive.runningCount - 1
            )
        } else {
            drive.currentName
        }

        val subText = if (drive.speedBytesPerSecond > 0) {
            "${drive.percent}% · ${Formatters.speed(drive.speedBytesPerSecond)}"
        } else {
            "${drive.percent}%"
        }

        return baseNotification(drive.chatId)
            .setContentTitle(driveLabels.titled(titleOf(drive), drive.chatId))
            .setContentText(text)
            .setSubText(subText)
            .setProgress(100, drive.percent, false)
    }

    private fun failureTitleOf(type: TransferType): String = applicationContext.getString(
        when (type) {
            TransferType.UPLOAD,
            TransferType.BACKUP -> R.string.notification_upload_failed

            TransferType.DOWNLOAD,
            TransferType.RESTORE,
            TransferType.REPLACE -> R.string.notification_download_failed
        }
    )

    private fun titleOf(drive: DriveTransferProgress): String = when {
        drive.uploading && drive.downloading -> applicationContext.getString(
            R.string.notification_transferring_many, drive.position, drive.total
        )

        drive.total == 1 && drive.uploading ->
            applicationContext.getString(R.string.notification_uploading_one)

        drive.total == 1 -> applicationContext.getString(R.string.notification_downloading_one)

        drive.uploading -> applicationContext.getString(
            R.string.notification_uploading_many, drive.position, drive.total
        )

        else -> applicationContext.getString(
            R.string.notification_downloading_many, drive.position, drive.total
        )
    }

    private fun baseNotification(chatId: Long? = null): NotificationCompat.Builder =
        NotificationCompat.Builder(applicationContext, AppNotifications.CHANNEL_TRANSFERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                appNotifications.screenIntent(
                    AppNotifications.DESTINATION_TRANSFERS,
                    QUEUE_REQUEST_CODE,
                    chatId
                )
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

    private fun foregroundInfo(notification: Notification): ForegroundInfo {
        val id = AppNotifications.NOTIFICATION_ID_TRANSFER_QUEUE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    companion object {
        const val UNIQUE_NAME = "transfer_queue"
        private const val TAG = "TransferQueueWorker"
        private const val QUEUE_REQUEST_CODE = 3
        private const val PROGRESS_ROW_LIMIT = 1000
        private const val PROGRESS_INTERVAL_MS = 1_000L
        private const val STALE_PROGRESS_MS = 120_000L
    }
}
