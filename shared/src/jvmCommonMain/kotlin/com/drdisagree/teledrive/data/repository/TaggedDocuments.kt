package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException

private const val TAG = "TaggedDocuments"
private const val SEARCH_LIMIT = 100

internal suspend fun TelegramClient.findTagged(
    chatId: Long,
    tag: String,
    fileName: String,
    isWanted: (RemoteDocument) -> Boolean
): List<RemoteDocument>? {
    val results = listOf(tag, fileName).map { searchOrNull(chatId, it) }
    val found = results.filterNotNull().flatten()
        .filter(isWanted)
        .distinctBy { it.messageId }
        .sortedByDescending { it.messageId }

    return found.takeIf { it.isNotEmpty() || null !in results }
}

private suspend fun TelegramClient.searchOrNull(
    chatId: Long,
    query: String
): List<RemoteDocument>? = try {
    searchDocuments(chatId, query, SEARCH_LIMIT)
} catch (e: TelegramException) {
    SafeLog.w(TAG, "Search failed: ${e.code}")
    null
}
