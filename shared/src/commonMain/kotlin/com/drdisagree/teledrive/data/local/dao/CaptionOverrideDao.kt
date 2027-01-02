package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.drdisagree.teledrive.data.local.entity.CaptionOverrideEntity

@Dao
interface CaptionOverrideDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(override: CaptionOverrideEntity): Long

    @Query(
        "UPDATE caption_overrides SET caption = :caption, clock = :clock, pendingPublish = :pending " +
                "WHERE chatId = :chatId AND messageId = :messageId " +
                "AND clock = :expectedClock AND caption = :expectedCaption"
    )
    suspend fun replaceIfUnchanged(
        chatId: Long,
        messageId: Long,
        caption: String,
        clock: Long,
        pending: Boolean,
        expectedClock: Long,
        expectedCaption: String
    ): Int

    @Query("SELECT * FROM caption_overrides WHERE chatId = :chatId")
    suspend fun inChat(chatId: Long): List<CaptionOverrideEntity>

    @Query("SELECT * FROM caption_overrides WHERE chatId = :chatId AND messageId IN (:messageIds)")
    suspend fun inMessages(chatId: Long, messageIds: List<Long>): List<CaptionOverrideEntity>

    @Query("SELECT * FROM caption_overrides WHERE chatId = :chatId AND messageId = :messageId")
    suspend fun byMessage(chatId: Long, messageId: Long): CaptionOverrideEntity?

    @Query("SELECT COUNT(*) FROM caption_overrides WHERE chatId = :chatId AND pendingPublish = 1")
    suspend fun pendingCount(chatId: Long): Int

    @Query(
        "UPDATE caption_overrides SET pendingPublish = 0 " +
                "WHERE chatId = :chatId AND messageId = :messageId AND clock = :clock"
    )
    suspend fun clearPendingPublish(chatId: Long, messageId: Long, clock: Long)

    @Query(
        "DELETE FROM caption_overrides WHERE chatId = :chatId AND caption = '' " +
                "AND pendingPublish = 0 AND clock < :threshold"
    )
    suspend fun deleteRemovalsOlderThan(chatId: Long, threshold: Long)

    @Query("DELETE FROM caption_overrides WHERE chatId = :chatId")
    suspend fun clearDrive(chatId: Long)
}
