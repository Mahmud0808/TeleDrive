package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.files.Urls
import com.drdisagree.teledrive.core.media.MediaPart
import com.drdisagree.teledrive.core.media.ThumbnailStore
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.ThumbnailEntity
import com.drdisagree.teledrive.desktop.media.player.VlcFrameGrabber
import com.drdisagree.teledrive.desktop.media.player.VlcPlayback
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.awt.Color
import java.awt.Image
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO
import com.drdisagree.teledrive.core.media.ApkIconExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Cache files are sealed when thumbnail encryption is on; non-images fall back to the thumbnail
 * Telegram holds. Videos uploaded without one, such as from older iOS builds, get a frame grabbed
 * from the Telegram stream instead.
 */
class DesktopThumbnailStore(
    private val storagePaths: AppStoragePaths,
    private val fileDao: FileDao,
    private val thumbnailDao: ThumbnailDao,
    private val telegramClient: TelegramClient,
    private val streamCrypto: StreamCrypto,
    private val wrappedKeyRepository: WrappedKeyRepository,
    private val settingsRepository: SettingsRepository
) : ThumbnailStore {

    private val generationSemaphore = Semaphore(3)

    /** One stream at a time keeps a folder of videos from saturating the connection. */
    private val streamSemaphore = Semaphore(1)
    private val streamServer = MediaStreamServer(responseLimit = STREAM_RESPONSE_BYTES)

    /** Videos whose stream gave no frame; not retried this session, as each try costs data. */
    private val streamFailures = ConcurrentHashMap.newKeySet<String>()


    override suspend fun thumbnailBytes(fileId: String): ByteArray? {
        if (!settingsRepository.preferences.first().linkPreviews && isNote(fileId)) {
            thumbnailDao.delete(fileId)
            return null
        }
        cachedBytes(fileId)?.let { return it }
        return generationSemaphore.withPermit { generate(fileId) }
            ?: streamVideoThumbnail(fileId)
    }

    private suspend fun cachedBytes(fileId: String): ByteArray? {
        val cached = thumbnailDao.byFileId(fileId) ?: return null
        val file = File(cached.path)
        if (!file.exists()) {
            thumbnailDao.delete(fileId)
            return null
        }
        thumbnailDao.touch(fileId, System.currentTimeMillis())
        val raw = file.readBytes()
        return if (cached.encrypted) {
            runCatching { streamCrypto.decryptBytes(thumbnailKey(), raw) }.getOrNull()
        } else raw
    }

    override suspend fun uploadThumbnailFile(fileId: String): File? {
        val bytes = thumbnailBytes(fileId) ?: return null
        val dir = File(storagePaths.cacheDir, "upload-thumbs").apply { mkdirs() }
        val target = File(dir, "$fileId.jpg")
        return runCatching {
            if (!target.exists() || !target.readBytes().contentEquals(bytes)) {
                target.writeBytes(bytes)
            }
            target
        }.getOrNull()
    }

    private suspend fun isNote(fileId: String): Boolean =
        fileDao.byId(fileId)?.let { MimeTypes.isText(it.mimeType) } == true

    private suspend fun generate(fileId: String): ByteArray? {
        val entity = fileDao.byId(fileId) ?: return null
        val local = entity.localPath?.let { path ->
            val file = File(path)
            when {
                !file.exists() -> null
                MimeTypes.isText(entity.mimeType) -> linkThumbnail(file)
                MimeTypes.isImage(entity.mimeType) -> decodeImageThumbnail(file)
                MimeTypes.isVideo(entity.mimeType) -> decodeVideoThumbnail(file)
                MimeTypes.isApk(entity.mimeType, file.name) -> decodeApkIcon(file)
                else -> null
            }
        }

        val jpegBytes = if (local != null) {
            toJpeg(local)
        } else {
            val iconFileId = entity.iconFileId
            if (iconFileId != null) {
                fetchIconBytes(entity, iconFileId) ?: fetchRemoteThumbnail(entity)
            } else {
                fetchRemoteThumbnail(entity)
            }
        } ?: return null
        return save(fileId, jpegBytes)
    }

    override suspend fun storeFromDecrypted(fileId: String, plain: File) {
        if (thumbnailDao.byFileId(fileId)?.let { File(it.path).exists() } == true) return
        val entity = fileDao.byId(fileId) ?: return
        if (!MimeTypes.isImage(entity.mimeType)) return
        generationSemaphore.withPermit {
            val image = decodeImageThumbnail(plain) ?: return@withPermit
            save(fileId, toJpeg(image))
        }
    }

    override suspend fun storeFromStream(
        fileId: String,
        parts: List<MediaPart>,
        encrypted: Boolean
    ) = Unit

    private suspend fun save(fileId: String, jpegBytes: ByteArray): ByteArray {
        val encrypt = settingsRepository.preferences.first().encryptThumbnails
        val stored = if (encrypt) {
            streamCrypto.encryptBytes(thumbnailKey(), jpegBytes)
        } else jpegBytes

        val dir = File(storagePaths.cacheDir, "thumbnails").apply { mkdirs() }
        val target = File(dir, "$fileId.thumb")
        runCatching { target.writeBytes(stored) }.onFailure { return jpegBytes }

        val now = System.currentTimeMillis()
        thumbnailDao.upsert(
            ThumbnailEntity(
                fileId = fileId,
                path = target.absolutePath,
                encrypted = encrypt,
                width = MAX_DIMENSION,
                height = MAX_DIMENSION,
                sizeBytes = stored.size.toLong(),
                generatedAt = now,
                lastAccessAt = now
            )
        )
        return jpegBytes
    }

    private suspend fun linkThumbnail(file: File): BufferedImage? {
        if (file.length() > LINK_NOTE_LIMIT) return null
        if (!settingsRepository.preferences.first().linkPreviews) return null
        val url = Urls.sole(file.readText()) ?: return null
        val imagePath = telegramClient
            .linkPreview(Urls.normalize(url), withImage = true)
            ?.imagePath
            ?: return null
        return File(imagePath).takeIf { it.exists() }?.let(::decodeImageThumbnail)
    }

    private fun decodeApkIcon(file: File): BufferedImage? {
        val bytes = ApkIconExtractor.extractIconBytes(file) ?: return null
        return runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull()
    }

    private suspend fun decodeVideoThumbnail(file: File): BufferedImage? =
        withContext(Dispatchers.IO) {
            runCatching { VlcFrameGrabber.grab(file) }.getOrNull()?.let(::scaleDown)
        }

    private fun decodeImageThumbnail(file: File): BufferedImage? =
        runCatching { ImageIO.read(file) }.getOrNull()?.let(::scaleDown)

    private fun scaleDown(original: BufferedImage): BufferedImage? = runCatching {
        if (original.width <= MAX_DIMENSION && original.height <= MAX_DIMENSION) {
            return@runCatching original
        }
        val scale = minOf(
            MAX_DIMENSION.toDouble() / original.width,
            MAX_DIMENSION.toDouble() / original.height
        )
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val scaled = original.getScaledInstance(targetW, targetH, IMAGE_SCALE_MODE)
        BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB).also { copy ->
            val graphics = copy.createGraphics()
            graphics.drawImage(scaled, 0, 0, Color.WHITE, null)
            graphics.dispose()
        }
    }.getOrNull()

    private fun toJpeg(image: BufferedImage): ByteArray {
        val rgb = if (image.type == BufferedImage.TYPE_INT_RGB) {
            image
        } else {
            BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB).also { copy ->
                val graphics = copy.createGraphics()
                graphics.drawImage(image, 0, 0, Color.WHITE, null)
                graphics.dispose()
            }
        }
        return ByteArrayOutputStream().use { output ->
            ImageIO.write(rgb, "jpg", output)
            output.toByteArray()
        }
    }

    private suspend fun fetchIconBytes(entity: FileEntity, iconFileId: String): ByteArray? {
        var readyPath: String? = null
        val rawRemoteFileId = iconFileId.substringBefore(":")
        runCatching {
            telegramClient.downloadDocument(rawRemoteFileId).collect { event ->
                if (event is TelegramDownloadEvent.Completed) {
                    readyPath = event.localPath
                }
            }
        }
        val path = readyPath ?: return null
        val rawBytes = runCatching { File(path).readBytes() }.getOrNull() ?: return null
        return if (entity.isEncrypted) {
            val key = wrappedKeyRepository.get(CryptoKeys.CONTENT) ?: return null
            runCatching { streamCrypto.decryptBytes(key, rawBytes) }.getOrNull()
        } else {
            rawBytes
        }
    }

    private suspend fun fetchRemoteThumbnail(entity: FileEntity): ByteArray? {
        val chatId = entity.chatId ?: return null
        val messageId = entity.messageId ?: return null
        if (MimeTypes.isText(entity.mimeType) &&
            !settingsRepository.preferences.first().linkPreviews
        ) return null
        return runCatching { telegramClient.fetchThumbnail(chatId, messageId) }.getOrNull()
    }

    /**
     * Streams just enough of an unencrypted single-part video for VLC to decode a frame, asking
     * Telegram for bounded ranges only. A partial download this leaves in TDLib's cache is
     * removed, unless the file was already cached.
     */
    private suspend fun streamVideoThumbnail(fileId: String): ByteArray? {
        if (!VlcPlayback.available || fileId in streamFailures) return null
        val entity = fileDao.byId(fileId) ?: return null
        val remoteFileId = entity.remoteFileId ?: return null
        if (!MimeTypes.isVideo(entity.mimeType) || entity.isEncrypted || entity.partCount > 0) {
            return null
        }
        return streamSemaphore.withPermit {
            // An earlier caller may have grabbed this video while this one waited.
            cachedBytes(fileId)?.let { return@withPermit it }
            // A grab outlives a caller that scrolls away: cancelling it after the download would
            // skip saving the frame and deleting the partial file, and the next caller would
            // stream it again.
            withContext(Dispatchers.IO + NonCancellable) { grabFromStream(entity, remoteFileId) }
        }
    }

    private suspend fun grabFromStream(entity: FileEntity, remoteFileId: String): ByteArray? {
        val alreadyCached = runCatching {
            telegramClient.resolveFile(remoteFileId).let { info ->
                info.isDownloadingCompleted || info.isDownloadingActive ||
                    info.downloadedPrefixSize > 0
            }
        }.getOrDefault(true)
        val startedAt = System.currentTimeMillis()
        var source: BoundedTelegramByteSource? = null
        val image = try {
            val url = streamServer.serve(entity.name, entity.mimeType) {
                BoundedTelegramByteSource(telegramClient, remoteFileId, STREAM_BUDGET_BYTES)
                    .also { source = it }
            }
            runCatching { VlcFrameGrabber.grabStream(url) }.getOrNull()
        } finally {
            streamServer.stop()
            if (!alreadyCached) {
                runCatching { telegramClient.deleteLocalCopy(remoteFileId) }
            }
        }
        val scaled = image?.let(::scaleDown)
        SafeLog.d(
            TAG,
            "stream thumbnail ${entity.id}: ${if (scaled != null) "ok" else "failed"}, " +
                "${(source?.requestedBytes ?: 0) / 1024} KiB requested of " +
                "${entity.sizeBytes / 1024} KiB in ${System.currentTimeMillis() - startedAt} ms"
        )
        if (scaled == null) {
            streamFailures += entity.id
            return null
        }
        return save(entity.id, toJpeg(scaled))
    }

    private fun thumbnailKey(): ByteArray =
        wrappedKeyRepository.getOrCreate(CryptoKeys.THUMBNAIL)

    private companion object {
        const val LINK_NOTE_LIMIT = 8L * 1024
        const val MAX_DIMENSION = 512
        const val IMAGE_SCALE_MODE = Image.SCALE_SMOOTH
        const val TAG = "DesktopThumbnailStore"

        /** Short responses keep VLC from reading far past the first frame. */
        const val STREAM_RESPONSE_BYTES = 512L * 1024L

        /** A grab needing more than this gives up rather than pull more of the video. */
        const val STREAM_BUDGET_BYTES = 16L * 1024L * 1024L
    }
}
