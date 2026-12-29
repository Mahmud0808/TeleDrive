package com.drdisagree.teledrive.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Size
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.files.SafePaths
import com.drdisagree.teledrive.core.files.Urls
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.ThumbnailEntity
import com.drdisagree.teledrive.domain.repository.SettingsRepository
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer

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
    private val driveKeys: DriveKeys,
    private val settingsRepository: SettingsRepository,
    private val streamedFrameSource: StreamedFrameSource,
    private val streamedFiles: StreamedFiles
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

    override suspend fun thumbnailBytes(fileId: String): ByteArray? {
        if (!settingsRepository.preferences.first().linkPreviews && isNote(fileId)) {
            thumbnailDao.delete(fileId)
            return null
        }

        sealLock(fileId).withLock {
            thumbnailDao.byFileId(fileId)?.let { cached ->
                val file = File(cached.path)
                if (file.exists()) {
                    thumbnailDao.touch(fileId, System.currentTimeMillis())
                    val raw = file.readBytes()
                    return if (cached.encrypted) {
                        runCatching {
                            streamCrypto.decryptBytes(thumbnailKey(), raw)
                        }.getOrNull()
                    } else raw
                }

                thumbnailDao.delete(fileId)
            }
        }

        return generationSemaphore.withPermit { generate(fileId) } ?: streamedThumbnail(fileId)
    }

    private suspend fun streamedThumbnail(fileId: String): ByteArray? {
        val entity = fileDao.byId(fileId) ?: return null
        if (entity.localPath?.let { File(it).exists() } == true) return null

        val isImage = MimeTypes.isImage(entity.mimeType)
        val frame = streamedFrameSource.grab(entity) { source ->
            withContext(Dispatchers.IO) {
                if (isImage) source.readFully()?.let(::decodeImageBytes) else streamedVideoFrame(source)
            }
        } ?: return null

        return save(fileId, toJpeg(frame))
    }

    override suspend fun uploadThumbnailFile(fileId: String): File? {
        val bytes = thumbnailBytes(fileId) ?: return null
        val dir = File(context.cacheDir, "upload-thumbs").apply { mkdirs() }
        val target = SafePaths.child(dir, "$fileId.jpg")

        return runCatching {
            if (!target.exists() || !target.readBytes().contentEquals(bytes)) {
                target.writeBytes(bytes)
            }

            target
        }.getOrNull()
    }

    override suspend fun telegramThumbnailFile(fileId: String): File? {
        val bytes = thumbnailBytes(fileId) ?: return null
        val jpeg = decodeBytesThumbnail(bytes, TELEGRAM_EDGE)?.let(::onWhite)?.let(::toJpeg)
            ?.takeIf { it.size <= TELEGRAM_MAX_BYTES }
            ?: return null

        val dir = File(context.cacheDir, "upload-thumbs").apply { mkdirs() }
        return runCatching { SafePaths.child(dir, "$fileId.tg.jpg").apply { writeBytes(jpeg) } }.getOrNull()
    }

    private suspend fun isNote(fileId: String): Boolean =
        fileDao.byId(fileId)?.let { MimeTypes.isText(it.mimeType) } == true

    private suspend fun generate(fileId: String): ByteArray? {
        val entity = fileDao.byId(fileId) ?: return null
        val bitmap = entity.localPath?.let { path ->
            val file = File(path)
            when {
                !file.exists() -> null
                MimeTypes.isText(entity.mimeType) -> if (entity.isEncrypted) null else linkThumbnail(file)
                else -> decodeThumbnail(file, entity.mimeType, entity.name)
            }
        }

        val thumbnail = if (bitmap != null) {
            encode(bitmap, entity)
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
        if (hasThumbnail(fileId)) return
        val entity = fileDao.byId(fileId) ?: return

        generationSemaphore.withPermit {
            val bitmap = decodeThumbnail(plain, entity.mimeType, entity.name) ?: return@withPermit
            save(fileId, encode(bitmap, entity))
        }
    }

    override suspend fun storeFromStream(fileId: String, parts: List<MediaPart>, encrypted: Boolean) {
        if (hasThumbnail(fileId)) return

        val key = if (encrypted) {
            driveKeys.get(fileDao.byId(fileId)?.chatId) ?: return
        } else {
            null
        }

        generationSemaphore.withPermit {
            val frame = PartedMediaByteSource(telegramClient, streamCrypto, parts, encrypted, key, streamedFiles)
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

    private fun scaledToFit(frame: Bitmap, maxEdge: Int = MAX_DIMENSION): Bitmap {
        val longest = maxOf(frame.width, frame.height)
        if (longest <= maxEdge) return frame

        val scale = maxEdge.toFloat() / longest
        val scaled = Bitmap.createScaledBitmap(
            frame,
            (frame.width * scale).toInt().coerceAtLeast(1),
            (frame.height * scale).toInt().coerceAtLeast(1),
            true
        )

        if (scaled !== frame) frame.recycle()
        return scaled
    }

    private fun encode(bitmap: Bitmap, entity: FileEntity): ByteArray =
        if (MimeTypes.isApk(entity.mimeType, entity.name)) {
            compress(scaledToFit(bitmap), Bitmap.CompressFormat.PNG)
        } else {
            toJpeg(bitmap)
        }

    private fun toJpeg(bitmap: Bitmap): ByteArray = compress(bitmap, Bitmap.CompressFormat.JPEG)

    private fun compress(bitmap: Bitmap, format: Bitmap.CompressFormat): ByteArray =
        ByteArrayOutputStream().use { output ->
            bitmap.compress(format, JPEG_QUALITY, output)
            bitmap.recycle()
            output.toByteArray()
        }

    private fun onWhite(bitmap: Bitmap): Bitmap {
        if (!bitmap.hasAlpha()) return bitmap

        val flat = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        flat.eraseColor(Color.WHITE)
        Canvas(flat).drawBitmap(bitmap, 0f, 0f, null)
        bitmap.recycle()

        return flat
    }

    private suspend fun save(fileId: String, thumbnail: ByteArray): ByteArray {
        val encrypt = settingsRepository.preferences.first().encryptThumbnails
        val stored = if (encrypt) {
            streamCrypto.encryptBytes(thumbnailKey(), thumbnail)
        } else thumbnail

        val dir = File(context.cacheDir, "thumbnails").apply { mkdirs() }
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

    private suspend fun linkThumbnail(file: File): Bitmap? {
        if (file.length() > LINK_NOTE_LIMIT) return null
        if (!settingsRepository.preferences.first().linkPreviews) return null
        val url = Urls.sole(file.readText()) ?: return null

        val imagePath = telegramClient
            .linkPreview(Urls.normalize(url), withImage = true)
            ?.imagePath
            ?: return null

        return File(imagePath).takeIf { it.exists() }?.let(::decodeImageThumbnail)
    }

    private fun decodeThumbnail(file: File, mimeType: String, fileName: String): Bitmap? =
        runCatching {
            when {
                MimeTypes.isImage(mimeType) -> decodeImageThumbnail(file)
                MimeTypes.isVideo(mimeType) -> decodeVideoThumbnail(file)
                MimeTypes.isApk(mimeType, fileName) -> decodeApkIcon(file)
                MimeTypes.isPdf(mimeType) -> decodePdfThumbnail(file)
                MimeTypes.isAudio(mimeType) -> decodeAudioArtwork(file)
                ThumbnailSupport.hasEmbeddedPreview(fileName) ->
                    EmbeddedPreview.extract(file, fileName)?.let(::decodeBytesThumbnail)
                else -> null
            }
        }.getOrNull()

    private fun decodePdfThumbnail(file: File): Bitmap? =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val scale = MAX_DIMENSION.toFloat() / maxOf(page.width, page.height, 1)
                    Bitmap.createBitmap(
                        (page.width * scale).toInt().coerceAtLeast(1),
                        (page.height * scale).toInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    ).apply {
                        eraseColor(Color.WHITE)
                        page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }

    private fun decodeAudioArtwork(file: File): Bitmap? {
        val retriever = MediaMetadataRetriever()
        val picture = try {
            retriever.setDataSource(file.absolutePath)
            retriever.embeddedPicture
        } finally {
            retriever.release()
        }

        return picture?.let(::decodeBytesThumbnail)
    }

    private fun decodeBytesThumbnail(bytes: ByteArray, maxEdge: Int = MAX_DIMENSION): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        val sample = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / maxEdge)
        val options = BitmapFactory.Options().apply { inSampleSize = sample }

        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?.let { scaledToFit(it, maxEdge) }
    }

    private fun decodeImageBytes(bytes: ByteArray): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return decodeBytesThumbnail(bytes)

        return runCatching {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE

                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_DIMENSION) {
                    val scale = MAX_DIMENSION.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull()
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

    private fun thumbnailKey(): ByteArray =
        wrappedKeyRepository.getOrCreate(CryptoKeys.THUMBNAIL)

    companion object {
        private const val LINK_NOTE_LIMIT = 8L * 1024
        private const val SEAL_LOCK_STRIPES = 16
        private const val MAX_DIMENSION = 512
        private const val JPEG_QUALITY = 82
        private const val TELEGRAM_EDGE = 320
        private const val TELEGRAM_MAX_BYTES = 200 * 1024
    }
}
