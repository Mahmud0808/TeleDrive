package com.drdisagree.teledrive.core.transfer

interface MaintenanceScheduler {

    fun scheduleAll(
        backupEnabled: Boolean,
        backupIntervalHours: Int,
        wifiOnly: Boolean,
        chargingOnly: Boolean,
        instantBackup: Boolean = false
    )
}
