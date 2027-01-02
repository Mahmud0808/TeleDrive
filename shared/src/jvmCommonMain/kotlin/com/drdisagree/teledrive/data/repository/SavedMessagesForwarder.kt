package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.domain.model.ForwardSavedPlan
import com.drdisagree.teledrive.domain.model.ForwardSavedResult

/**
 * Forwards unencrypted, fully uploaded channel messages (including every part of a split file)
 * to Saved Messages in ascending batches per source chat.
 */
class SavedMessagesForwarder(
    private val fileDao: FileDao,
    private val telegramClient: TelegramClient
) {

    suspend fun plan(ids: List<String>): ForwardSavedPlan {
        val prepared = prepare(ids)
        return ForwardSavedPlan(
            fileIds = prepared.fileIds,
            eligible = prepared.targets.size,
            skippedEncrypted = prepared.skippedEncrypted,
            skippedNotUploaded = prepared.skippedNotUploaded
        )
    }

    suspend fun forward(ids: List<String>): AppResult<ForwardSavedResult> {
        val prepared = prepare(ids)
        val outcome = sendAll(prepared.targets)

        var forwarded = 0
        var unconfirmed = 0
        var failed = 0
        for (pairs in prepared.targets) {
            when {
                pairs.all { it in outcome.confirmed } -> forwarded++
                pairs.any { it in outcome.unconfirmed } && pairs.none { it in outcome.failed } ->
                    unconfirmed++
                else -> failed++
            }
        }

        return AppResult.Success(
            ForwardSavedResult(
                forwarded = forwarded,
                skippedEncrypted = prepared.skippedEncrypted,
                skippedNotUploaded = prepared.skippedNotUploaded,
                failed = failed,
                unconfirmed = unconfirmed,
                error = outcome.error
            )
        )
    }

    private suspend fun prepare(ids: List<String>): PreparedForward {
        val distinct = ids.distinct()
        val live = distinct.chunked(SQL_BATCH)
            .flatMap { fileDao.byIds(it) }
            .filter { it.trashedAt == null }
        val partsByFile = live.map { it.id }
            .chunked(SQL_BATCH)
            .flatMap { fileDao.partsOfAll(it) }
            .groupBy { it.fileId }

        val targets = mutableListOf<List<Pair<Long, Long>>>()
        var skippedEncrypted = 0
        var skippedNotUploaded = 0
        for (entity in live) {
            val pairs = requiredPairsOf(entity, partsByFile[entity.id].orEmpty())
            when {
                pairs == null -> skippedNotUploaded++
                entity.isEncrypted -> skippedEncrypted++
                else -> targets += pairs
            }
        }

        return PreparedForward(distinct, targets, skippedEncrypted, skippedNotUploaded)
    }

    private fun requiredPairsOf(
        entity: FileEntity,
        parts: List<FilePartEntity>
    ): List<Pair<Long, Long>>? {
        if (parts.isNotEmpty() || entity.partCount > 1) {
            val expected = maxOf(entity.partCount, 1)
            val resolved = parts.sortedBy { it.partIndex }.mapNotNull { part ->
                val chatId = part.chatId
                val messageId = part.messageId
                if (chatId != null && messageId != null) chatId to messageId else null
            }
            return resolved.takeIf { it.size == parts.size && it.size >= expected }
        }

        val chatId = entity.chatId
        val messageId = entity.messageId
        return if (chatId != null && messageId != null) listOf(chatId to messageId) else null
    }

    private suspend fun sendAll(targets: List<List<Pair<Long, Long>>>): ForwardPairsOutcome {
        val byChat = targets.flatten().distinct().groupBy({ it.first }, { it.second })
        val confirmed = mutableSetOf<Pair<Long, Long>>()
        val failed = mutableSetOf<Pair<Long, Long>>()
        val unconfirmed = mutableSetOf<Pair<Long, Long>>()
        var error: AppError? = null
        var stopAll = false

        for ((chatId, messageIds) in byChat) {
            if (stopAll) continue
            val outcome = sendChat(chatId, messageIds.sorted())
            confirmed += outcome.confirmed.map { chatId to it }
            failed += outcome.failed.map { chatId to it }
            unconfirmed += outcome.unconfirmed.map { chatId to it }
            if (error == null) error = outcome.error
            if (outcome.stopAll) stopAll = true
        }

        return ForwardPairsOutcome(confirmed, failed, unconfirmed, error)
    }

    private suspend fun sendChat(chatId: Long, sortedIds: List<Long>): ChatForwardOutcome {
        val confirmed = mutableSetOf<Long>()
        val failed = mutableSetOf<Long>()
        val unconfirmed = mutableSetOf<Long>()
        var error: AppError? = null
        var stopChat = false
        var stopAll = false

        for (batch in sortedIds.chunked(FORWARD_BATCH)) {
            if (stopChat || stopAll) continue
            try {
                val result = telegramClient.forwardToSavedMessages(chatId, batch)
                confirmed += result.confirmed
                failed += result.failed
                unconfirmed += result.unconfirmed
                if (error == null) error = result.error
                stopAll = result.unconfirmed.isNotEmpty() || result.error.stopsAll()
                stopChat = result.error != null
            } catch (e: TelegramException) {
                val mapped = e.toAppError()
                if (error == null) error = mapped
                if (e.isTimeout) unconfirmed += batch else failed += batch
                stopAll = mapped.stopsAll()
                stopChat = true
            }
        }

        return ChatForwardOutcome(confirmed, failed, unconfirmed, error, stopAll)
    }

    private fun AppError?.stopsAll(): Boolean =
        this is AppError.RateLimited ||
            this is AppError.NetworkUnavailable ||
            this is AppError.Timeout

    private companion object {
        const val SQL_BATCH = 500
        const val FORWARD_BATCH = 100
    }
}
