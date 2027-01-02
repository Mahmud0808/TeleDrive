package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.components.SelectionCapabilities
import com.drdisagree.teledrive.presentation.components.openMessage
import com.drdisagree.teledrive.presentation.platform.TelegramLinkOpener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramMessageLinkTest {

    @Test
    fun `an uploaded file points at its channel post`() {
        val link = TelegramMessageLink.of(file(CHANNEL, SENT))

        assertEquals("https://t.me/c/1234567890/42", link?.webUrl)
        assertEquals("tg://privatepost?channel=1234567890&post=42", link?.appUrl)
    }

    @Test
    fun `a file without a sent channel post has no link`() {
        assertNull(TelegramMessageLink.of(file(null, null)))
        assertNull(TelegramMessageLink.of(file(CHANNEL, null)))
        assertNull(TelegramMessageLink.of(file(CHANNEL, SENT + 1)))
        assertNull(TelegramMessageLink.of(file(PRIVATE_CHAT, SENT)))
        assertNull(TelegramMessageLink.of(file(BASIC_GROUP, SENT)))
    }

    @Test
    fun `only a single selected file has a link`() {
        val uploaded = file(CHANNEL, SENT)

        assertEquals(TelegramMessageLink.of(uploaded), SelectionCapabilities.of(listOf(uploaded)).soleTelegramLink)
        assertNull(SelectionCapabilities.of(listOf(uploaded, uploaded.copy(id = "2"))).soleTelegramLink)
        assertNull(SelectionCapabilities.of(emptyList()).soleTelegramLink)
    }

    @Test
    fun `the app opens first and the website is the fallback`() {
        val link = checkNotNull(TelegramMessageLink.of(file(CHANNEL, SENT)))

        val installed = FakeOpener(canOpenTelegram = true)
        assertTrue(installed.openMessage(link))
        assertEquals(listOf(link.appUrl), installed.opened)

        val missing = FakeOpener(canOpenTelegram = false)
        assertTrue(missing.openMessage(link))
        assertEquals(listOf(link.webUrl), missing.opened)

        val broken = FakeOpener(canOpenTelegram = true, works = false)
        assertFalse(broken.openMessage(link))
        assertEquals(listOf(link.appUrl, link.webUrl), broken.opened)
    }

    private class FakeOpener(
        override val canOpenTelegram: Boolean,
        private val works: Boolean = true
    ) : TelegramLinkOpener {
        val opened = mutableListOf<String>()

        override fun open(link: String): Boolean {
            opened += link
            return works
        }
    }

    private fun file(chatId: Long?, messageId: Long?) = DriveFile(
        id = "1",
        folderId = null,
        name = "file.pdf",
        sizeBytes = 1,
        mimeType = "application/pdf",
        category = FileCategory.DOCUMENT,
        localPath = null,
        contentHash = null,
        chatId = chatId,
        messageId = messageId,
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.BACKED_UP,
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        isEncrypted = false,
        width = null,
        height = null,
        durationMs = null,
        trashedAt = null,
        createdAt = 0,
        modifiedAt = 0,
        addedAt = 0
    )

    private companion object {
        const val CHANNEL = -1_001_234_567_890L
        const val PRIVATE_CHAT = 1_234_567_890L
        const val BASIC_GROUP = -1_234_567L
        const val SENT = 42L shl 20
    }
}
