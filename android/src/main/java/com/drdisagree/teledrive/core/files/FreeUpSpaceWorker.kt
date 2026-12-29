package com.drdisagree.teledrive.core.files

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.repository.FileRepository

class FreeUpSpaceWorker(
    appContext: Context,
    params: WorkerParameters,
    private val fileRepository: FileRepository,
    private val appNotifications: AppNotifications
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        appNotifications.createChannels()
        runCatching { setForeground(getForegroundInfo()) }

        while (!isStopped) {
            val result = fileRepository.freeUpSpace()
            if (result !is AppResult.Success) return Result.failure()

            val cleanup = result.value
            if (cleanup.consentRequest != null) break
            if (cleanup.deletedCount == 0) break
        }

        return Result.success()
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = NotificationCompat.Builder(
            applicationContext,
            AppNotifications.CHANNEL_TRANSFERS
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(applicationContext.getString(R.string.notification_free_up_space_title))
            .setContentText(
                applicationContext.getString(R.string.notification_free_up_space_running)
            )
            .setProgress(0, 0, true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                appNotifications.screenIntent(AppNotifications.DESTINATION_FILES, REQUEST_CODE)
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

        val id = AppNotifications.NOTIFICATION_ID_FREE_UP_SPACE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    companion object {
        const val UNIQUE_NAME = "free-up-space"
        private const val REQUEST_CODE = 7
    }
}
