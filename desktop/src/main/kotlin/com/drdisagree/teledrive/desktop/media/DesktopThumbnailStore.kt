package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.files.SafePaths
import com.drdisagree.teledrive.core.files.Urls
import com.drdisagree.teledrive.core.media.MediaPart
import com.drdisagree.teledrive.core.media.StreamedFrameSource
import com.drdisagree.teledrive.core.media.ThumbnailStore
import com.drdisagree.teledrive.core.media.downloadIcon
import com.drdisagree.teledrive.core.telegram.TelegramClient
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
import javax.imageio.ImageIO
import com.drdisagree.teledrive.core.media.ApkIconExtractor
import com.drdisagree.teledrive.core.media.AudioArtwork
import com.drdisagree.teledrive.core.media.EmbeddedPreview
import com.drdisagree.teledrive.core.media.ThumbnailSupport
import com.drdisagree.teledrive.core.media.readFully
import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Cache files are sealed when thumbnail encryption is on; non-images fall back to the thumbnail
 * Telegram holds.
 */
class DesktopThumbnailStore(
    private val storagePaths: AppStoragePaths,
    private val fileDao: FileDao,
    private val thumbnailDao: ThumbnailDao,
    private val telegramClient: TelegramClient,
    private val streamCrypto: StreamCrypto,
    private val wrappedKeyRepository: WrappedKeyRepository,
    private val driveKeys: DriveKeys,
    private val settingsRepository: SettingsRepository,
    private val streamedFrameSource: StreamedFrameSource
) : ThumbnailStore {

    private val generationSemaphore = Semaphore(3)
    private val sealLocks = Array(SEAL_LOCK_STRIPES) { Mutex() }

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { migratePlaintextThumbnails() }
        }
    }

    private suspend fun migratePlaintextThumbnails() {
        if (!settingsRepository.preferences.first().encryptThumbnails) return
        thumbnailDao.plaintext().forEach { sealInPlace(it.fileId) }
    }

    private suspend fun sealInPlace(fileId: String) = sealLock(fileId).withLock {
        val current = thumbnailDao.byFileId(fileId)?.takeUnless { it.encrypted } ?: return@withLock
        val file = File(current.path)
        if (!file.exists()) {
            thumbnailDao.delete(fileId)
            return@withLock
        }

        val sealed = streamCrypto.encryptBytes(thumbnailKey(), file.readBytes())
        runCatching { file.writeBytes(sealed) }.onSuccess {
            thumbnailDao.upsert(current.copy(encrypted = true, sizeBytes = sealed.size.toLong()))
        }
    }

    private fun sealLock(fileId: String): Mutex =
        sealLocks[Math.floorMod(fileId.hashCode(), sealLocks.size)]

    private val videoSemaphore = Semaphore(2)
    private val streamServer = MediaStreamServer(responseLimit = STREAM_RESPONSE_BYTES)

    override suspend fun thumbnailBytes(fileId: String): ByteArray? {
        if (!settingsRepository.preferences.first().linkPreviews && isNote(fileId)) {
            thumbnailDao.delete(fileId)
            return null
        }

        cachedBytes(fileId)?.let { return it }

        val isVideo = fileDao.byId(fileId)?.let { MimeTypes.isVideo(it.mimeType) } == true
        val semaphore = if (isVideo) videoSemaphore else generationSemaphore
        return semaphore.withPermit { generate(fileId) }
            ?: streamedThumbnail(fileId)
    }

    private suspend fun cachedBytes(fileId: String): ByteArray? {
        sealLock(fileId).withLock {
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
    }

    override suspend fun telegramThumbnailFile(fileId: String): File? {
        val bytes = thumbnailBytes(fileId) ?: return null
        val jpeg = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull()
            ?.let { scaleDown(it, TELEGRAM_EDGE) }
            ?.let(::toJpeg)
            ?.takeIf { it.size <= TELEGRAM_MAX_BYTES }
            ?: return null

        val dir = File(storagePaths.cacheDir, "upload-thumbs").apply { mkdirs() }
        return runCatching { SafePaths.child(dir, "$fileId.tg.jpg").apply { writeBytes(jpeg) } }.getOrNull()
    }

    override suspend fun uploadThumbnailFile(fileId: String): File? {
        val bytes = thumbnailBytes(fileId) ?: return null
        val dir = File(storagePaths.cacheDir, "upload-thumbs").apply { mkdirs() }
        val target = SafePaths.child(dir, "$fileId.jpg")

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
                MimeTypes.isText(entity.mimeType) -> if (entity.isEncrypted) null else linkThumbnail(file)
                MimeTypes.isVideo(entity.mimeType) -> decodeVideoThumbnail(file)
                else -> decodeFileThumbnail(file, entity.mimeType, entity.name)
            }
        }

        val thumbnail = if (local != null) {
            encode(local, entity)
        } else {
            val iconFileId = entity.iconFileId
            if (iconFileId != null) {
                fetchIconBytes(entity, iconFileId) ?: fetchRemoteThumbnail(entity)
            } else {
                fetchRemoteThumbnail(entity)
            }
        } ?: return null

        return save(fileId, thumbnail)
    }

    override suspend fun storeFromDecrypted(fileId: String, plain: File) {
        if (thumbnailDao.byFileId(fileId)?.let { File(it.path).exists() } == true) return
        val entity = fileDao.byId(fileId) ?: return

        generationSemaphore.withPermit {
            val image = decodeFileThumbnail(plain, entity.mimeType, entity.name)
                ?: return@withPermit

            save(fileId, encode(image, entity))
        }
    }

    override suspend fun storeFromStream(
        fileId: String,
        parts: List<MediaPart>,
        encrypted: Boolean
    ) = Unit

    private suspend fun save(fileId: String, thumbnail: ByteArray): ByteArray {
        val encrypt = settingsRepository.preferences.first().encryptThumbnails
        val stored = if (encrypt) {
            streamCrypto.encryptBytes(thumbnailKey(), thumbnail)
        } else thumbnail

        val dir = File(storagePaths.cacheDir, "thumbnails").apply { mkdirs() }
        val target = SafePaths.child(dir, "$fileId.thumb")
        runCatching { target.writeBytes(stored) }.onFailure { return thumbnail }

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
        return thumbnail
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

    private fun decodeFileThumbnail(file: File, mimeType: String, fileName: String): BufferedImage? =
        runCatching {
            when {
                MimeTypes.isImage(mimeType) -> decodeImageThumbnail(file)
                MimeTypes.isApk(mimeType, fileName) -> decodeApkIcon(file)
                MimeTypes.isPdf(mimeType) -> decodePdfThumbnail(file)
                MimeTypes.isAudio(mimeType) -> AudioArtwork.extract(file)?.let(::decodeBytesThumbnail)
                ThumbnailSupport.hasEmbeddedPreview(fileName) ->
                    EmbeddedPreview.extract(file, fileName)?.let(::decodeBytesThumbnail)
                else -> null
            }
        }.getOrNull()

    private fun decodePdfThumbnail(file: File): BufferedImage? =
        Loader.loadPDF(file).use { document ->
            if (document.numberOfPages <= 0) return null

            val page = document.getPage(0).cropBox
            val scale = MAX_DIMENSION / maxOf(page.width, page.height, 1f)

            PDFRenderer(document).renderImage(0, scale, ImageType.RGB)
        }

    private fun decodeBytesThumbnail(bytes: ByteArray): BufferedImage? =
        ImageIO.read(ByteArrayInputStream(bytes))?.let(::scaleDown)

    private fun decodeApkIcon(file: File): BufferedImage? {
        val bytes = ApkIconExtractor.extractIconBytes(file) ?: return null
        return runCatching { decodeBytesThumbnail(bytes) }.getOrNull()
    }

    private suspend fun decodeVideoThumbnail(file: File): BufferedImage? =
        withContext(Dispatchers.IO) {
            runCatching { VlcFrameGrabber.grab(file) }.getOrNull()?.let(::scaleDown)
        }

    private fun decodeImageThumbnail(file: File): BufferedImage? =
        runCatching { ImageIO.read(file) }.getOrNull()
            ?.let(::scaleDown)
            ?.let { ExifOrientation.apply(it, ExifOrientation.of(file)) }

    private fun decodeImageBytes(bytes: ByteArray): BufferedImage? =
        decodeBytesThumbnail(bytes)?.let { ExifOrientation.apply(it, ExifOrientation.of(bytes)) }

    private fun scaleDown(
        original: BufferedImage,
        maxEdge: Int = MAX_DIMENSION
    ): BufferedImage? = runCatching {
        if (original.width <= maxEdge && original.height <= maxEdge) {
            return@runCatching original
        }

        val scale = minOf(
            maxEdge.toDouble() / original.width,
            maxEdge.toDouble() / original.height
        )
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val scaled = original.getScaledInstance(targetW, targetH, IMAGE_SCALE_MODE)

        val type = if (original.colorModel.hasAlpha()) {
            BufferedImage.TYPE_INT_ARGB
        } else {
            BufferedImage.TYPE_INT_RGB
        }

        BufferedImage(targetW, targetH, type).also { copy ->
            val graphics = copy.createGraphics()
            graphics.drawImage(scaled, 0, 0, null)
            graphics.dispose()
        }
    }.getOrNull()

    private fun encode(image: BufferedImage, entity: FileEntity): ByteArray =
        if (MimeTypes.isApk(entity.mimeType, entity.name)) write(image, "png") else toJpeg(image)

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

        return write(rgb, "jpg")
    }

    private fun write(image: BufferedImage, format: String): ByteArray =
        ByteArrayOutputStream().use { output ->
            ImageIO.write(image, format, output)
            output.toByteArray()
        }

    private suspend fun fetchIconBytes(entity: FileEntity, iconFileId: String): ByteArray? {
        val path = telegramClient.downloadIcon(entity.chatId, iconFileId) ?: return null
        val rawBytes = runCatching { File(path).readBytes() }.getOrNull() ?: return null

        return if (entity.isEncrypted) {
            val key = driveKeys.get(entity.chatId) ?: return null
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

    private suspend fun streamedThumbnail(fileId: String): ByteArray? {
        val entity = fileDao.byId(fileId) ?: return null
        val isImage = MimeTypes.isImage(entity.mimeType)
        if (!isImage && !VlcPlayback.available) return null

        val image = streamedFrameSource.grab(entity) { source ->
            withContext(Dispatchers.IO) {
                if (isImage) {
                    source.readFully()?.let(::decodeImageBytes)
                } else {
                    try {
                        val url = streamServer.serve(entity.name, entity.mimeType) { source }
                        VlcFrameGrabber.grabStream(url)
                    } finally {
                        streamServer.stop()
                    }
                }
            }
        } ?: return null

        val scaled = scaleDown(image) ?: return null
        return save(entity.id, toJpeg(scaled))
    }

    private fun thumbnailKey(): ByteArray =
        wrappedKeyRepository.getOrCreate(CryptoKeys.THUMBNAIL)

    private companion object {
        const val LINK_NOTE_LIMIT = 8L * 1024
        const val SEAL_LOCK_STRIPES = 16
        const val MAX_DIMENSION = 512
        const val TELEGRAM_EDGE = 320
        const val TELEGRAM_MAX_BYTES = 200 * 1024
        const val IMAGE_SCALE_MODE = Image.SCALE_SMOOTH
        const val STREAM_RESPONSE_BYTES = 512L * 1024L
    }
}
