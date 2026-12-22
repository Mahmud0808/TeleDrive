package com.drdisagree.teledrive.presentation.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class AndroidPowerSaveMonitor(private val context: Context) : PowerSaveMonitor {

    override val powerSaving: Flow<Boolean> = callbackFlow {
        val power = context.getSystemService(PowerManager::class.java)
        trySend(power?.isPowerSaveMode == true)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(power?.isPowerSaveMode == true)
            }
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        awaitClose { context.unregisterReceiver(receiver) }
    }.distinctUntilChanged()
}
