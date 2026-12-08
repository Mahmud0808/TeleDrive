package com.drdisagree.teledrive.core.media

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class StreamingService : Service() {

    private val server: LocalStreamServer by inject()
    private val appNotifications: AppNotifications by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var watcher: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopStreaming()
            return START_NOT_STICKY
        }
        appNotifications.createChannels()
        ServiceCompat.startForeground(
            this,
            AppNotifications.NOTIFICATION_ID_STREAM,
            notification(intent?.getStringExtra(EXTRA_NAME).orEmpty()),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        watcher?.cancel()
        watcher = scope.launch {
            while (true) {
                delay(CHECK_INTERVAL_MS.milliseconds)
                val idleFor = System.currentTimeMillis() - server.lastActivityAt
                if (!server.isServing || (!server.isBusy && idleFor > IDLE_TIMEOUT_MS)) {
                    stopStreaming()
                    break
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun notification(fileName: String) =
        NotificationCompat.Builder(this, AppNotifications.CHANNEL_STREAMING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_streaming_title, fileName))
            // File names are as private as the files themselves, so they stay off the lock screen.
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(
                0,
                getString(R.string.notification_streaming_stop),
                PendingIntent.getService(
                    this,
                    REQUEST_STOP,
                    Intent(this, StreamingService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    private fun stopStreaming() {
        server.stopAll()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.drdisagree.teledrive.STOP_STREAMING"
        private const val EXTRA_NAME = "name"
        private const val REQUEST_STOP = 1
        private const val CHECK_INTERVAL_MS = 30_000L
        private const val IDLE_TIMEOUT_MS = 5 * 60_000L

        fun start(context: Context, fileName: String) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StreamingService::class.java).putExtra(EXTRA_NAME, fileName)
            )
        }
    }
}
