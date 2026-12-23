package com.drdisagree.teledrive.core.common

data class NotificationTarget(
    val destination: String,
    val chatId: Long? = null
)
