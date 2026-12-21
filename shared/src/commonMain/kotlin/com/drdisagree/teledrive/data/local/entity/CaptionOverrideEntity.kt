package com.drdisagree.teledrive.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "caption_overrides", primaryKeys = ["chatId", "messageId"])
data class CaptionOverrideEntity(
    val chatId: Long,
    val messageId: Long,
    val caption: String,
    val clock: Long,
    @ColumnInfo(defaultValue = "0") val pendingPublish: Boolean = false
)
