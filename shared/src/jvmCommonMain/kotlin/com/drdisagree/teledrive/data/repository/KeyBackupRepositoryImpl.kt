package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.KeyBackupCodec
import com.drdisagree.teledrive.core.crypto.KeyUnavailableException
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.domain.repository.KeyBackupRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.io.File
import kotlinx.coroutines.CancellationException

class KeyBackupRepositoryImpl(
    private val storagePaths: AppStoragePaths,
    private val telegramClient: TelegramClient,
    private val keyBackupCodec: KeyBackupCodec,
    private val wrappedKeyRepository: WrappedKeyRepository,
    private val driveKeys: DriveKeys,
    private val channelDao: StorageChannelDao,
    private val settingsRepository: SettingsRepository,
    private val manifestCodec: ManifestCodec
) : KeyBackupRepository {

    override suspend fun createBackup(
        chatId: Long,
        passphrase: CharArray,
        hint: String?
    ): AppResult<Unit> = runTelegram {
        if (driveKeys.usesSharedKey(chatId)) {
            return@runTelegram backUpSharedKey(chatId, passphrase, hint)
        }

        val previous = existingBackup(chatId, ownKey = true)
        val key = driveKeys.ownKey(chatId)
            ?: if (previous != null || driveKeys.usesOwnKey(chatId)) {
                return@runTelegram AppResult.Failure(restoreFirst())
            } else {
                driveKeys.createOwnKey(chatId)
            }

        val result = replaceBackup(
            chatId = chatId,
            blob = keyBackupCodec.encode(key, passphrase, hint, ownKey = true),
            ownKey = true,
            previous = previous
        )

        if (result is AppResult.Success) driveKeys.markOwnKey(chatId)
        result
    }

    private suspend fun backUpSharedKey(
        chatId: Long,
        passphrase: CharArray,
        hint: String?
    ): AppResult<Unit> {
        val previous = existingBackup(chatId, ownKey = false)
        if (!driveKeys.hasSharedKey() &&
            (previous != null || sharedBackupElsewhere(chatId) != null)
        ) {
            return AppResult.Failure(restoreFirst())
        }

        val contentKey = wrappedKeyRepository.getOrCreate(CryptoKeys.CONTENT)
        previous?.let { keepForOtherDrives(chatId, it) }

        val result = replaceBackup(
            chatId = chatId,
            blob = keyBackupCodec.encode(contentKey, passphrase, hint),
            ownKey = false,
            previous = previous
        )

        if (result is AppResult.Success) {
            settingsRepository.update { it.copy(keyBackupCreated = true) }
        }

        return result
    }

    private fun restoreFirst() = AppError.UnsupportedOperation(
        "This channel already holds a key backup, and this device has no " +
                "key yet. Restore the existing backup with its passphrase first, " +
                "or files encrypted with the old key can never be decrypted."
    )

    override suspend fun restore(chatId: Long, passphrase: CharArray): AppResult<Boolean> =
        runTelegram {
            val blob = backupFor(chatId)?.let { download(it) }
                ?: return@runTelegram AppResult.Failure(AppError.NotFound)
            val key = keyBackupCodec.decode(blob, passphrase)
                ?: return@runTelegram AppResult.Success(false)

            if (keyBackupCodec.readInfo(blob)?.ownKey == true) {
                driveKeys.store(driveKeys.ownAlias(chatId), key)
                driveKeys.markOwnKey(chatId)
            } else {
                driveKeys.store(CryptoKeys.CONTENT, key)
                settingsRepository.update { it.copy(keyBackupCreated = true) }
            }

            AppResult.Success(true)
        }

    override suspend fun backupHint(chatId: Long): AppResult<String?> = runTelegram {
        val blob = backupFor(chatId)?.let { download(it) }
            ?: return@runTelegram AppResult.Failure(AppError.NotFound)
        AppResult.Success(keyBackupCodec.readInfo(blob)?.hint)
    }

    private suspend fun replaceBackup(
        chatId: Long,
        blob: ByteArray,
        ownKey: Boolean,
        previous: RemoteDocument?
    ): AppResult<Unit> {
        if (!upload(chatId, blob, ownKey)) {
            return AppResult.Failure(AppError.UnsupportedOperation("Key backup upload did not complete"))
        }

        previous?.let { runCatching { telegramClient.deleteMessages(chatId, listOf(it.messageId)) } }
        return AppResult.Success(Unit)
    }

    private suspend fun upload(chatId: Long, blob: ByteArray, ownKey: Boolean): Boolean {
        var uploaded = false
        val staging = File(storagePaths.cacheDir, KeyBackupCodec.BACKUP_FILE_NAME)
        staging.writeBytes(blob)

        try {
            telegramClient.uploadDocument(
                chatId = chatId,
                localPath = staging.absolutePath,
                fileName = KeyBackupCodec.BACKUP_FILE_NAME,
                mimeType = "application/octet-stream",
                caption = if (ownKey) "$BACKUP_MARKER $OWN_KEY_MARKER" else BACKUP_MARKER
            ).collect { event ->
                if (event is TelegramUploadEvent.Completed) uploaded = true
            }
        } finally {
            staging.delete()
        }

        return uploaded
    }

    private suspend fun keepForOtherDrives(chatId: Long, previous: RemoteDocument) {
        val others = channelDao.all().map { it.chatId }
            .filter { it != chatId && driveKeys.usesSharedKey(it) }
            .filter { existingBackup(it, ownKey = false) == null }
        if (others.isEmpty()) return

        val blob = download(previous) ?: return
        others.forEach { other -> runCatching { upload(other, blob, ownKey = false) } }
    }

    private suspend fun backupFor(chatId: Long): RemoteDocument? = when {
        driveKeys.usesOwnKey(chatId) -> existingBackup(chatId, ownKey = true)
        driveKeys.usesSharedKey(chatId) ->
            existingBackup(chatId, ownKey = false) ?: sharedBackupElsewhere(chatId)

        else -> backupForUnmarkedDrive(chatId)
    }

    private suspend fun backupForUnmarkedDrive(chatId: Long): RemoteDocument? {
        var sharedBackup: RemoteDocument? = null
        var holdsSharedKeyFiles = false
        var fromMessageId = 0L
        var pages = 0

        while (pages++ < MAX_PAGES) {
            val page = telegramClient.fetchDocuments(chatId, fromMessageId, PAGE_SIZE)
            page.documents.firstOrNull { isOwnKeyBackup(it) }?.let { return it }

            if (sharedBackup == null) {
                sharedBackup = page.documents.firstOrNull { isBackup(it) }
            }

            if (!holdsSharedKeyFiles) {
                holdsSharedKeyFiles = page.documents.any { manifestCodec.usesSharedKey(it.caption) }
            }

            if (page.nextFromMessageId == 0L) {
                return sharedBackup
                    ?: if (holdsSharedKeyFiles) sharedBackupElsewhere(chatId) else null
            }

            fromMessageId = page.nextFromMessageId
        }

        return sharedBackup ?: sharedBackupElsewhere(chatId)
    }

    private suspend fun sharedBackupElsewhere(chatId: Long): RemoteDocument? {
        val others = channelDao.all().map { it.chatId }
            .filter { it != chatId && !driveKeys.usesOwnKey(it) }

        for (other in others) {
            existingBackup(other, ownKey = false)?.let { return it }
        }

        return null
    }

    private suspend fun download(document: RemoteDocument): ByteArray? {
        var localPath: String? = null
        telegramClient.downloadDocument(document.remoteFileId).collect { event ->
            if (event is TelegramDownloadEvent.Completed) localPath = event.localPath
        }

        val bytes = localPath?.let(::File)?.takeIf { it.exists() }?.readBytes()
        runCatching { telegramClient.deleteLocalCopy(document.remoteFileId) }

        return bytes
    }

    private suspend fun existingBackup(chatId: Long, ownKey: Boolean): RemoteDocument? {
        var fromMessageId = 0L
        var pages = 0

        while (pages++ < MAX_PAGES) {
            val page = telegramClient.fetchDocuments(chatId, fromMessageId, PAGE_SIZE)
            page.documents.firstOrNull { isBackup(it) && isOwnKeyBackup(it) == ownKey }
                ?.let { return it }

            if (page.nextFromMessageId == 0L) return null
            fromMessageId = page.nextFromMessageId
        }

        return null
    }

    private suspend fun <T> runTelegram(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (e: TelegramException) {
        AppResult.Failure(
            if (e.isRateLimit) AppError.RateLimited(e.retryAfterSeconds ?: 0)
            else AppError.TelegramError(e.code, e.message)
        )
    } catch (_: KeyUnavailableException) {
        AppResult.Failure(AppError.KeyUnreadable)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SafeLog.w(TAG, "Key backup failed", e)
        AppResult.Failure(AppError.Unknown(e.message))
    }

    companion object {
        private const val TAG = "KeyBackupRepository"
        const val BACKUP_MARKER = "#teledrive-keybackup"
        const val OWN_KEY_MARKER = "#drivekey"
        private const val PAGE_SIZE = 100
        private const val MAX_PAGES = 200

        fun isBackup(document: RemoteDocument): Boolean =
            document.fileName == KeyBackupCodec.BACKUP_FILE_NAME ||
                    document.caption.startsWith(BACKUP_MARKER)

        fun isOwnKeyBackup(document: RemoteDocument): Boolean =
            isBackup(document) && document.caption.contains(OWN_KEY_MARKER)
    }
}
