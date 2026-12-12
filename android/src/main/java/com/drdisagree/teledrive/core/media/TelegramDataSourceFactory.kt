package com.drdisagree.teledrive.core.media

import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.telegram.TelegramClient

@UnstableApi
class TelegramDataSourceFactory(
    private val telegramClient: TelegramClient,
    private val streamCrypto: StreamCrypto,
    private val driveKeys: DriveKeys
) {

    fun create(remoteFileId: String): DataSource.Factory =
        DataSource.Factory { TelegramDataSource(telegramClient, remoteFileId) }

    /**
     * The content key is read here rather than carried through the UI, keeping key material out of
     * composed state.
     */
    fun createParted(
        parts: List<MediaPart>,
        encrypted: Boolean,
        chatId: Long?
    ): DataSource.Factory = DataSource.Factory {
        val key = if (encrypted) driveKeys.get(chatId) else null
        PartedTelegramDataSource(telegramClient, streamCrypto, parts, encrypted, key)
    }
}
