package com.drdisagree.teledrive.domain.model

import com.drdisagree.teledrive.core.network.NetworkStatus

object AutoDownload {
    const val OFF = 0
    const val NO_LIMIT = -1
    const val DEFAULT_LIMIT_MB = 10

    fun allows(prefs: UserPreferences, sizeBytes: Long, network: NetworkStatus): Boolean {
        val limit = prefs.autoDownloadLimitMb
        if (limit == OFF) return false
        if (limit != NO_LIMIT && sizeBytes > limit * MEGABYTE) return false

        return !prefs.autoDownloadWifiOnly || network == NetworkStatus.UNMETERED
    }

    private const val MEGABYTE = 1024L * 1024
}
