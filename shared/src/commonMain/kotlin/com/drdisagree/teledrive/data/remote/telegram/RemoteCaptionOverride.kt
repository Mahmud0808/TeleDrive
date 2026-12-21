package com.drdisagree.teledrive.data.remote.telegram

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteCaptionOverride(
    @SerialName("m") val messageId: Long,
    @SerialName("c") val caption: String,
    @SerialName("t") val clock: Long
)
