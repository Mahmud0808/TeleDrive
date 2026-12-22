package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconDownloadTest {

    private val requested = mutableListOf<String>()

    private fun telegram(
        readable: Set<String>,
        ownId: String? = null
    ) = object : TelegramClient by unused() {
        override suspend fun getDocument(chatId: Long, messageId: Long): RemoteDocument? =
            ownId?.takeIf { chatId == CHAT && messageId == ICON_MESSAGE }?.let {
                RemoteDocument(chatId, messageId, it, "unique", "icon.tde", "", 1, "", 0)
            }

        override fun downloadDocument(remoteFileId: String): Flow<TelegramDownloadEvent> = flow {
            requested += remoteFileId
            if (remoteFileId !in readable) error("Wrong remote file identifier")
            emit(TelegramDownloadEvent.Completed("/cache/$remoteFileId", 1))
        }
    }

    @Test
    fun `an icon from another device is fetched through its message`() = runBlocking {
        val path = telegram(readable = setOf("own"), ownId = "own")
            .downloadIcon(CHAT, "foreign:$ICON_MESSAGE")

        assertEquals("/cache/own", path)
        assertEquals(listOf("own"), requested)
    }

    @Test
    fun `the stored id is used when the message cannot be read`() = runBlocking {
        val path = telegram(readable = setOf("foreign")).downloadIcon(CHAT, "foreign:$ICON_MESSAGE")

        assertEquals("/cache/foreign", path)
    }

    @Test
    fun `the stored id is tried when the message id fails`() = runBlocking {
        val path = telegram(readable = setOf("foreign"), ownId = "stale")
            .downloadIcon(CHAT, "foreign:$ICON_MESSAGE")

        assertEquals("/cache/foreign", path)
        assertEquals(listOf("stale", "foreign"), requested)
    }

    @Test
    fun `nothing is returned when no id can be read`() = runBlocking {
        assertNull(telegram(readable = emptySet()).downloadIcon(CHAT, "foreign:$ICON_MESSAGE"))
    }

    private companion object {
        const val CHAT = -100L
        const val ICON_MESSAGE = 42L
    }
}
