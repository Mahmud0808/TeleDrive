package com.drdisagree.teledrive.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Size
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.files.Urls
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.ThumbnailEntity
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Cache files are sealed when thumbnail encryption is on, so private media never sits readable in
 * the cache.
 */
class AndroidThumbnailStore(
    private val context: Context,
    private val fileDao: FileDao,
    private val thumbnailDao: ThumbnailDao,
    private val telegramClient: TelegramClient,
    private val streamCrypto: StreamCrypto,
    private val wrappedKeyRepository: WrappedKeyRepository,
    private val settingsRepository: SettingsRepository,
    private val networkMonitor: NetworkMonitor
) : ThumbnailStore {

    private val generationSemaphore = Semaphore(3)

    /**
     * Fetching a whole file just to draw its thumbnail is the slow path, so only a couple run at
     * once and they never hold up the quick local or Telegram-provided thumbnails.
     */
    private val downloadSemaphore = Semaphore(2)

    override suspend fun thumbnailBytes(fileId: String): ByteArray? {
        if (!settingsRepository.preferences.first().linkPreviews && isNote(fileId)) {
            thumbnailDao.delete(fileId)
            return null
        }
        readCached(fileId)?.let { return it }
        return generationSemaphore.withPermit { generate(fileId) }
            ?: downloadSemaphore.withPermit {
                // Another request may have produced it while this one waited.
                readCached(fileId) ?: generateFromDownload(fileId)
            }
    }

    private suspend fun readCached(fileId: String): ByteArray? {
        val cached = thumbnailDao.byFileId(fileId) ?: return null
        val file = File(cached.path)
        if (!file.exists()) {
            thumbnailDao.delete(fileId)
            return null
        }
        thumbnailDao.touch(fileId, System.currentTimeMillis())
        val raw = runCatching { file.readBytes() }.getOrNull() ?: return null
        return if (cached.encrypted) {
            runCatching { streamCrypto.decryptBytes(thumbnailKey(), raw) }.getOrNull()
        } else raw
    }

    /**
     * Last resort for a cloud-only photo, video or PDF that has no usable thumbnail in Telegram,
     * which is always the case for encrypted uploads made before thumbnails were sealed and sent
     * alongside them. A small file is fetched in the background, decrypted into a scratch file,
     * turned into a thumbnail and deleted again, so the thumbnail shows without opening the file.
     * The size cap is lower on mobile data.
     */
    private suspend fun generateFromDownload(fileId: String): ByteArray? {
        val entity = fileDao.byId(fileId) ?: return null
        if (entity.trashedAt != null) return null
        val supported = MimeTypes.isImage(entity.mimeType) ||
                MimeTypes.isVideo(entity.mimeType) ||
                MimeTypes.isPdf(entity.mimeType)
        if (!supported) return null
        val remoteFileId = entity.remoteFileId ?: return null
        if (entity.messageId == null) return null
        if (entity.localPath?.let { File(it).exists() } == true) return null
        val limit = when (networkMonitor.currentStatus()) {
            NetworkStatus.UNMETERED -> DOWNLOAD_LIMIT_UNMETERED
            NetworkStatus.METERED -> DOWNLOAD_LIMIT_METERED
            NetworkStatus.UNAVAILABLE -> return null
        }
        if (entity.sizeBytes <= 0 || entity.sizeBytes > limit) return null
        val key = if (entity.isEncrypted) {
            wrappedKeyRepository.get(CryptoKeys.CONTENT) ?: return null
        } else null

        var downloadedPath: String? = null
        runCatching {
            telegramClient.downloadDocument(remoteFileId).collect { event ->
                if (event is TelegramDownloadEvent.Completed) downloadedPath = event.localPath
            }
        }
        val downloaded = downloadedPath?.let(::File)?.takeIf { it.exists() } ?: return null

        val scratchDir = File(context.cacheDir, "thumbnail-sources").apply { mkdirs() }
        val extension = FileNameUtils.sanitize(entity.name.substringAfterLast('.', "bin"))
        val scratch = File(scratchDir, "${entity.id}.$extension")
        return try {
            val source = if (key != null) {
                downloaded.inputStream().buffered().use { input ->
                    scratch.outputStream().buffered().use { output ->
                        streamCrypto.decryptStream(key, input, output)
                    }
                }
                scratch
            } else {
                downloaded
            }
            val bitmap = decodeThumbnail(source, entity.mimeType) ?: return null
            save(fileId, toJpeg(bitmap))
        } catch (failure: Exception) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            null
        } finally {
            scratch.delete()
            runCatching { telegramClient.deleteLocalCopy(remoteFileId) }
        }
    }

    override suspend fun uploadThumbnailFile(fileId: String): File? {
        val bytes = thumbnailBytes(fileId) ?: return null
        val dir = File(context.cacheDir, "upload-thumbs").apply { mkdirs() }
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
        val bitmap = entity.localPath?.let { path ->
            val file = File(path)
            when {
                !file.exists() -> null
                MimeTypes.isText(entity.mimeType) -> linkThumbnail(file)
                else -> decodeThumbnail(file, entity.mimeType)
            }
        }

        val jpegBytes = if (bitmap != null) {
            toJpeg(bitmap)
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
        if (hasThumbnail(fileId)) return
        val entity = fileDao.byId(fileId) ?: return
        generationSemaphore.withPermit {
            val bitmap = decodeThumbnail(plain, entity.mimeType) ?: return@withPermit
            save(fileId, toJpeg(bitmap))
        }
    }

    override suspend fun storeFromDecryptedBytes(fileId: String, bytes: ByteArray) {
        if (hasThumbnail(fileId)) return
        val entity = fileDao.byId(fileId) ?: return
        if (!MimeTypes.isImage(entity.mimeType)) return
        generationSemaphore.withPermit {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val sample = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / MAX_DIMENSION)
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return@withPermit
            save(fileId, toJpeg(scaledToFit(bitmap)))
        }
    }

    override suspend fun storeFromStream(fileId: String, parts: List<MediaPart>, encrypted: Boolean) {
        if (hasThumbnail(fileId)) return
        val key = if (encrypted) wrappedKeyRepository.get(CryptoKeys.CONTENT) ?: return else null
        generationSemaphore.withPermit {
            val frame = PartedMediaByteSource(telegramClient, streamCrypto, parts, encrypted, key)
                .use { source -> runCatching { streamedVideoFrame(source) }.getOrNull() }
                ?: return@withPermit
            save(fileId, toJpeg(frame))
        }
    }

    private suspend fun hasThumbnail(fileId: String): Boolean =
        thumbnailDao.byFileId(fileId)?.let { File(it.path).exists() } == true

    private fun streamedVideoFrame(source: MediaByteSource): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(ByteSourceMediaDataSource(source))
            retriever.frameAtTime?.let(::scaledToFit)
        } finally {
            retriever.release()
        }
    }

    private fun scaledToFit(frame: Bitmap): Bitmap {
        val longest = maxOf(frame.width, frame.height)
        if (longest <= MAX_DIMENSION) return frame
        val scale = MAX_DIMENSION.toFloat() / longest
        val scaled = Bitmap.createScaledBitmap(
            frame,
            (frame.width * scale).toInt().coerceAtLeast(1),
            (frame.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== frame) frame.recycle()
        return scaled
    }

    private fun toJpeg(bitmap: Bitmap): ByteArray = ByteArrayOutputStream().use { output ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        bitmap.recycle()
        output.toByteArray()
    }

    private suspend fun save(fileId: String, jpegBytes: ByteArray): ByteArray {
        val encrypt = settingsRepository.preferences.first().encryptThumbnails
        val stored = if (encrypt) {
            streamCrypto.encryptBytes(thumbnailKey(), jpegBytes)
        } else jpegBytes

        val dir = File(context.cacheDir, "thumbnails").apply { mkdirs() }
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

    private suspend fun linkThumbnail(file: File): Bitmap? {
        if (file.length() > LINK_NOTE_LIMIT) return null
        val prefs = settingsRepository.preferences.first()
        if (!prefs.linkPreviews || (prefs.encryptFiles && prefs.keyBackupCreated)) return null
        val url = Urls.sole(file.readText()) ?: return null
        val normalized = Urls.normalize(url)
        val meta = telegramClient.linkPreview(normalized, withImage = true) ?: return null
        val imagePath = meta.imagePath ?: return null
        return File(imagePath).takeIf { it.exists() }?.let(::decodeImageThumbnail)
    }

    private fun decodeThumbnail(file: File, mimeType: String): Bitmap? = runCatching {
        when {
            MimeTypes.isImage(mimeType) -> decodeImageThumbnail(file)
            MimeTypes.isVideo(mimeType) -> decodeVideoThumbnail(file)
            MimeTypes.isApk(mimeType, file.name) -> decodeApkIcon(file)
            MimeTypes.isPdf(mimeType) -> decodePdfThumbnail(file)
            else -> null
        }
    }.getOrNull()

    /** Renders the first page on white, scaled to the thumbnail size. */
    private fun decodePdfThumbnail(file: File): Bitmap? {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            val renderer = PdfRenderer(descriptor)
            try {
                if (renderer.pageCount <= 0) return null
                val page = renderer.openPage(0)
                try {
                    val longest = maxOf(page.width, page.height).coerceAtLeast(1)
                    val scale = MAX_DIMENSION.toFloat() / longest
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bitmap
                } finally {
                    page.close()
                }
            } finally {
                renderer.close()
            }
        } finally {
            runCatching { descriptor.close() }
        }
    }

    private fun decodeApkIcon(file: File): Bitmap? {
        val bitmapFromPm = runCatching {
            val pm = context.packageManager
            val info = pm.getPackageArchiveInfo(file.absolutePath, 0)
            val appInfo = info?.applicationInfo
            if (appInfo != null) {
                appInfo.sourceDir = file.absolutePath
                appInfo.publicSourceDir = file.absolutePath
                val drawable = appInfo.loadIcon(pm)
                if (drawable != null) {
                    return@runCatching drawableToBitmap(drawable)
                }
            }
            null
        }.getOrNull()

        if (bitmapFromPm != null) return bitmapFromPm

        val bytes = ApkIconExtractor.extractIconBytes(file) ?: return null
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else MAX_DIMENSION
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else MAX_DIMENSION
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun decodeImageThumbnail(file: File): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ThumbnailUtils.createImageThumbnail(file, Size(MAX_DIMENSION, MAX_DIMENSION), null)
        } else {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            val sample = maxOf(
                1,
                maxOf(options.outWidth, options.outHeight) / MAX_DIMENSION
            )
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }

    private fun decodeVideoThumbnail(file: File): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ThumbnailUtils.createVideoThumbnail(file, Size(MAX_DIMENSION, MAX_DIMENSION), null)
        } else {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                retriever.frameAtTime
            } finally {
                retriever.release()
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
        val rawBytes = runCatching { File(path).readBytes() }.getOrNull()
        runCatching { telegramClient.deleteLocalCopy(rawRemoteFileId) }
        if (rawBytes == null) return null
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
        val prefs = settingsRepository.preferences.first()
        if (MimeTypes.isText(entity.mimeType) &&
            (entity.isEncrypted || !prefs.linkPreviews || (prefs.encryptFiles && prefs.keyBackupCreated))
        ) return null
        return runCatching { telegramClient.fetchThumbnail(chatId, messageId) }.getOrNull()
    }

    private fun thumbnailKey(): ByteArray =
        wrappedKeyRepository.getOrCreate(CryptoKeys.THUMBNAIL)

    companion object {
        private const val LINK_NOTE_LIMIT = 8L * 1024
        private const val MAX_DIMENSION = 512
        private const val JPEG_QUALITY = 82
        private const val DOWNLOAD_LIMIT_UNMETERED = 25L * 1024 * 1024
        private const val DOWNLOAD_LIMIT_METERED = 10L * 1024 * 1024
    }
}
