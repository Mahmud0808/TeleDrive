package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.RemoteDocumentPage
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.testing.unused
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class ChatsTelegram : TelegramClient by unused() {
    private val documents = mutableListOf<RemoteDocument>()
    private val files = mutableMapOf<String, File>()
    val deleted = mutableListOf<Long>()
    val pagesRead = mutableListOf<Long>()
    val searched = mutableListOf<Long>()
    var searchable: (RemoteDocument) -> Boolean = { true }
    var onSearch: () -> Unit = {}
    private var nextMessageId = 1L

    fun addFiles(chatId: Long, count: Int) = repeat(count) {
        documents += document(chatId, nextMessageId++, fileName = "$it.jpg", caption = "", sizeBytes = 1)
    }

    fun add(chatId: Long, fileName: String, caption: String, bytes: ByteArray = ByteArray(1)) {
        val messageId = nextMessageId++
        val file = File.createTempFile("chat", ".bin").apply { writeBytes(bytes) }
        val document = document(chatId, messageId, fileName, caption, bytes.size.toLong())

        documents += document
        files[document.remoteFileId] = file
    }

    private fun document(
        chatId: Long,
        messageId: Long,
        fileName: String,
        caption: String,
        sizeBytes: Long
    ) = RemoteDocument(
        chatId = chatId,
        messageId = messageId,
        remoteFileId = "remote-$messageId",
        uniqueFileId = "unique-$messageId",
        fileName = fileName,
        mimeType = "application/octet-stream",
        sizeBytes = sizeBytes,
        caption = caption,
        dateSeconds = 1
    )

    override suspend fun searchDocuments(
        chatId: Long,
        query: String,
        limit: Int
    ): List<RemoteDocument> {
        searched += chatId
        onSearch()

        return documents
            .filter { it.chatId == chatId && searchable(it) }
            .filter { query in it.caption || query in it.fileName }
            .sortedByDescending { it.messageId }
            .take(limit)
    }

    override suspend fun getDocument(chatId: Long, messageId: Long): RemoteDocument? =
        documents.firstOrNull { it.chatId == chatId && it.messageId == messageId }

    override suspend fun fetchDocuments(
        chatId: Long,
        fromMessageId: Long,
        limit: Int
    ): RemoteDocumentPage {
        pagesRead += chatId

        val page = documents
            .filter { it.chatId == chatId }
            .sortedByDescending { it.messageId }
            .filter { fromMessageId == 0L || it.messageId < fromMessageId }
            .take(limit)

        return RemoteDocumentPage(
            documents = page,
            nextFromMessageId = if (page.size < limit) 0L else page.last().messageId
        )
    }

    override fun uploadDocument(
        chatId: Long,
        localPath: String,
        fileName: String,
        mimeType: String,
        caption: String,
        thumbnailPath: String?
    ): Flow<TelegramUploadEvent> {
        add(chatId, fileName, caption, File(localPath).readBytes())
        return flowOf(TelegramUploadEvent.Completed(documents.last()))
    }

    override fun downloadDocument(remoteFileId: String): Flow<TelegramDownloadEvent> {
        val file = files[remoteFileId] ?: return flowOf()
        return flowOf(TelegramDownloadEvent.Completed(file.absolutePath, file.length()))
    }

    override suspend fun deleteLocalCopy(remoteFileId: String) = Unit

    override suspend fun deleteMessages(chatId: Long, messageIds: List<Long>) {
        deleted += messageIds
        documents.removeAll { it.chatId == chatId && it.messageId in messageIds }
    }

    fun cleanUp() = files.values.forEach { it.delete() }
}
