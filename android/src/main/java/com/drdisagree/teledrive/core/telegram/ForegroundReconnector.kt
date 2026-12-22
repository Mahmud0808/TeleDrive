package com.drdisagree.teledrive.core.telegram

import android.app.Activity
import android.app.Application
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class ForegroundReconnector(
    private val scope: CoroutineScope,
    private val connectionState: () -> TelegramConnectionState,
    private val reconnect: suspend () -> Unit
) : Application.ActivityLifecycleCallbacks {

    private var startedActivities = 0

    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
    }

    internal fun onStarted() {
        if (startedActivities++ > 0) return

        when (connectionState()) {
            TelegramConnectionState.READY, TelegramConnectionState.UPDATING -> Unit
            else -> scope.launch { reconnect() }
        }
    }

    internal fun onStopped() {
        startedActivities = (startedActivities - 1).coerceAtLeast(0)
    }

    override fun onActivityStarted(activity: Activity) = onStarted()

    override fun onActivityStopped(activity: Activity) = onStopped()

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
