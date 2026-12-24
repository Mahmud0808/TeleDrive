package com.drdisagree.teledrive.presentation.home

internal data class HomeCounts(
    val total: Int,
    val remoteBytes: Long,
    val backedUp: Int,
    val pending: Int,
    val failed: Int,
    val localOnly: Int = 0,
    val unavailable: Int = 0,
    val offlineBytes: Long = 0
) {
    val notBackedUp: Int get() = (total - backedUp - unavailable).coerceAtLeast(0)
}
