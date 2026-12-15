package com.drdisagree.teledrive.presentation.preview

import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.media.ThumbnailStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_archive_failed
import com.drdisagree.teledrive.resources.preview_document_empty
import com.drdisagree.teledrive.resources.preview_document_failed
import com.drdisagree.teledrive.presentation.preview.document.CsvReader
import com.drdisagree.teledrive.presentation.preview.document.DocumentContent
import com.drdisagree.teledrive.presentation.preview.document.DocumentFormat
import com.drdisagree.teledrive.presentation.preview.document.DocxReader
import com.drdisagree.teledrive.presentation.preview.document.EpubReader
import com.drdisagree.teledrive.presentation.preview.document.OdpReader
import com.drdisagree.teledrive.presentation.preview.document.OdsReader
import com.drdisagree.teledrive.presentation.preview.document.OdtReader
import com.drdisagree.teledrive.presentation.preview.document.PptxReader
import com.drdisagree.teledrive.presentation.preview.document.RtfReader
import com.drdisagree.teledrive.presentation.preview.document.SheetContent
import com.drdisagree.teledrive.presentation.preview.document.XlsxReader
import com.drdisagree.teledrive.resources.preview_fetch_failed
import com.drdisagree.teledrive.resources.preview_no_copy_available
import com.drdisagree.teledrive.resources.preview_no_preview_for_type
import com.drdisagree.teledrive.resources.preview_only_zip
import com.drdisagree.teledrive.resources.preview_read_failed
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.ApkIconExtractor
import com.drdisagree.teledrive.core.media.MediaPart
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.data.local.dao.CacheDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.entity.CacheEntryEntity
import com.drdisagree.teledrive.data.local.entity.CacheEntryType
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import net.lingala.zip4j.ZipFile
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Original local files are always plaintext; only remote copies and caches are ever encrypted. */
class PreviewContentResolver(
    private val storagePaths: AppStoragePaths,
    private val telegramClient: TelegramClient,
    private val streamCrypto: StreamCrypto,
    private val driveKeys: DriveKeys,
    private val cacheDao: CacheDao,
    private val filePartDao: FilePartDao,
    private val settingsRepository: SettingsRepository,
    private val thumbnailStore: ThumbnailStore,
    private val dispatchers: DispatcherProvider
) {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val cachedPaths = ConcurrentHashMap<String, String>()

    fun cachedPathOf(fileId: String): String? = cachedPaths[fileId]?.takeIf { File(it).isFile }

    fun resolve(file: DriveFile): Flow<PreviewContent> = flow {
        emit(PreviewContent.Loading)
        val localPath = file.localPath?.takeIf { File(it).exists() }
        if (localPath != null) {
            emit(fromLocal(file, localPath))
            return@flow
        }

        val remoteFileId = file.remoteFileId
        if (!file.hasRemoteCopy || remoteFileId == null) {
            emit(PreviewContent.Failed(Res.string.preview_no_copy_available))
            return@flow
        }

        val prefs = settingsRepository.preferences.first()
        val isMedia = file.category == FileCategory.VIDEO || file.category == FileCategory.AUDIO
        val parts = if (isMedia) filePartDao.partsOf(file.id) else emptyList()

        if (prefs.streamBeforeDownload && isMedia && parts.isNotEmpty()) {
            val mediaParts = parts.mapNotNull { part ->
                part.remoteFileId?.let { MediaPart(it, part.plainOffset, part.plainSize) }
            }
            if (mediaParts.size == parts.size &&
                (!file.isEncrypted || driveKeys.exists(file.chatId))
            ) {
                captureVideoFrame(file, mediaParts)
                emit(
                    PreviewContent.StreamedMedia(
                        remoteFileId = remoteFileId,
                        isAudio = file.category == FileCategory.AUDIO,
                        parts = mediaParts,
                        encrypted = file.isEncrypted,
                        chatId = file.chatId
                    )
                )
                return@flow
            }
        }

        if (prefs.streamBeforeDownload && isMedia && parts.isEmpty()) {
            if (!file.isEncrypted) {
                emit(
                    PreviewContent.StreamedMedia(
                        remoteFileId = remoteFileId,
                        isAudio = file.category == FileCategory.AUDIO
                    )
                )
                return@flow
            }

            if (driveKeys.exists(file.chatId)) {
                val single = listOf(MediaPart(remoteFileId, 0, file.sizeBytes))
                captureVideoFrame(file, single)
                emit(
                    PreviewContent.StreamedMedia(
                        remoteFileId = remoteFileId,
                        isAudio = file.category == FileCategory.AUDIO,
                        parts = single,
                        encrypted = true,
                        chatId = file.chatId
                    )
                )
                return@flow
            }
        }

        // Only small files are fetched on open, so browsing stays instant and a large transfer
        // never starts unasked.
        val autoFetchable = file.sizeBytes <= AUTO_PREVIEW_LIMIT &&
                (MimeTypes.isImage(file.mimeType) ||
                        isTextFile(file) ||
                        MimeTypes.isPdf(file.mimeType) ||
                        DocumentFormat.of(file.name) != null ||
                        MimeTypes.isApk(file.mimeType, file.name))
        if (!autoFetchable) {
            emit(PreviewContent.RequiresDownload(file.sizeBytes))
            return@flow
        }

        val cached = fetchToCache(file) { transferred, total ->
            emit(PreviewContent.DownloadProgress(transferred, total))
        }
        if (cached == null) {
            emit(PreviewContent.Failed(Res.string.preview_fetch_failed))
        } else {
            cachedPaths[file.id] = cached.absolutePath
            emit(fromLocal(file, cached.absolutePath))
            if (file.isEncrypted && MimeTypes.isImage(file.mimeType)) {
                runCatching { thumbnailStore.storeFromDecrypted(file.id, cached) }
            }
        }
    }
        .catch { failure ->
            SafeLog.w(TAG, "Preview failed", failure)
            emit(PreviewContent.Failed(Res.string.preview_fetch_failed))
        }
        .flowOn(dispatchers.io)

    private fun captureVideoFrame(file: DriveFile, parts: List<MediaPart>) {
        if (!file.isEncrypted || file.category != FileCategory.VIDEO) return
        scope.launch {
            runCatching { thumbnailStore.storeFromStream(file.id, parts, encrypted = true) }
        }
    }

    private fun fromLocal(file: DriveFile, path: String): PreviewContent {
        val format = DocumentFormat.of(file.name)
        return when {
            MimeTypes.isImage(file.mimeType) -> PreviewContent.Image(File(path))
            MimeTypes.isVideo(file.mimeType) -> PreviewContent.LocalMedia(path, isAudio = false)
            MimeTypes.isAudio(file.mimeType) -> PreviewContent.LocalMedia(path, isAudio = true)
            MimeTypes.isPdf(file.mimeType) -> PreviewContent.Pdf(path)
            format != null -> readDocument(format, path, file.name)
            isTextFile(file) -> readText(path)
            MimeTypes.isArchive(file.mimeType) -> readArchive(file, path)
            MimeTypes.isApk(file.mimeType, file.name) -> readApk(path)
            else -> PreviewContent.Unsupported(Res.string.preview_no_preview_for_type)
        }
    }

    private fun isTextFile(file: DriveFile): Boolean =
        MimeTypes.isText(file.mimeType) || MimeTypes.isTextName(file.name)

    private fun readDocument(format: DocumentFormat, path: String, name: String): PreviewContent = runCatching {
        val source = File(path)
        when (format) {
            DocumentFormat.DOCX -> document(DocxReader.read(source))
            DocumentFormat.ODT -> document(OdtReader.read(source))
            DocumentFormat.PPTX -> document(PptxReader.read(source))
            DocumentFormat.ODP -> document(OdpReader.read(source))
            DocumentFormat.EPUB -> document(EpubReader.read(source))
            DocumentFormat.RTF -> document(RtfReader.read(source))
            DocumentFormat.XLSX -> spreadsheet(XlsxReader.read(source))
            DocumentFormat.ODS -> spreadsheet(OdsReader.read(source))
            DocumentFormat.CSV -> spreadsheet(CsvReader.read(source, ',', name))
            DocumentFormat.TSV -> spreadsheet(CsvReader.read(source, '\t', name))
        }
    }.getOrElse { failure ->
        SafeLog.w(TAG, "Document preview failed", failure)
        PreviewContent.Failed(Res.string.preview_document_failed)
    }

    private fun document(content: DocumentContent): PreviewContent =
        if (content.blocks.isEmpty()) {
            PreviewContent.Unsupported(Res.string.preview_document_empty)
        } else {
            PreviewContent.Document(content)
        }

    private fun spreadsheet(sheets: List<SheetContent>): PreviewContent =
        if (sheets.all { sheet -> sheet.rows.all { row -> row.all(String::isBlank) } }) {
            PreviewContent.Unsupported(Res.string.preview_document_empty)
        } else {
            PreviewContent.Spreadsheet(sheets.filter { it.rows.isNotEmpty() }.ifEmpty { sheets })
        }

    private fun readApk(path: String): PreviewContent = runCatching {
        val file = File(path)
        val iconBytes = ApkIconExtractor.extractIconBytes(file)
        if (iconBytes != null) {
            PreviewContent.Image(iconBytes)
        } else {
            PreviewContent.Unsupported(Res.string.preview_no_preview_for_type)
        }
    }.getOrElse { PreviewContent.Unsupported(Res.string.preview_no_preview_for_type) }

    private fun readText(path: String): PreviewContent = runCatching {
        val target = File(path)
        val truncated = target.length() > TEXT_LIMIT
        val bytes = target.inputStream().use { stream ->
            val buffer = ByteArray(TEXT_LIMIT)
            var read = 0
            while (read < TEXT_LIMIT) {
                val count = stream.read(buffer, read, TEXT_LIMIT - read)
                if (count <= 0) break
                read += count
            }
            buffer.copyOf(read)
        }
        PreviewContent.PlainText(String(bytes, Charsets.UTF_8), truncated)
    }.getOrElse { PreviewContent.Failed(Res.string.preview_read_failed) }

    private fun readArchive(file: DriveFile, path: String): PreviewContent {
        if (file.mimeType != "application/zip") {
            return PreviewContent.Unsupported(Res.string.preview_only_zip)
        }
        return runCatching {
            val entries = ZipFile(path).fileHeaders.map { header ->
                ArchiveEntry(
                    name = header.fileName,
                    sizeBytes = header.uncompressedSize,
                    compressedBytes = header.compressedSize,
                    isDirectory = header.isDirectory
                )
            }
            PreviewContent.Archive(entries, "ZIP")
        }.getOrElse { PreviewContent.Failed(Res.string.preview_archive_failed) }
    }

    private suspend fun fetchToCache(
        file: DriveFile,
        onProgress: suspend (Long, Long) -> Unit
    ): File? {
        val previewDir = File(storagePaths.cacheDir, "previews").apply { mkdirs() }
        val version = file.remoteUniqueId ?: file.messageId?.toString()
        val prefix = "${file.id}-$version-"
        val name = FileNameUtils.fitBytes(
            FileNameUtils.sanitize(file.name),
            MAX_FILE_NAME_BYTES - prefix.encodeToByteArray().size
        )
        val target = File(previewDir, prefix + name)
        if (target.exists() && target.length() > 0) {
            cacheDao.touch(target.absolutePath, System.currentTimeMillis())
            return target
        }
        dropOlderPreviews(file.id, target)

        val remoteFileId = file.remoteFileId
        if (remoteFileId == null) {
            SafeLog.w(TAG, "Preview fetch skipped for ${file.id}: no remote file")
            return null
        }
        var tdlibPath: String? = null
        telegramClient.downloadDocument(remoteFileId)
            .collect { event ->
                when (event) {
                    is TelegramDownloadEvent.Progress ->
                        onProgress(event.transferredBytes, event.totalBytes)

                    is TelegramDownloadEvent.Completed -> tdlibPath = event.localPath
                }
            }
        val source = tdlibPath?.let(::File)?.takeIf { it.exists() }
        if (source == null) {
            SafeLog.w(
                TAG,
                "Preview fetch for ${file.id} ended without a file, path=${tdlibPath != null}"
            )
            return null
        }

        val success = runCatching {
            if (file.isEncrypted) {
                val key = driveKeys.get(file.chatId)
                    ?: error("Encryption key missing")
                source.inputStream().buffered().use { input ->
                    target.outputStream().buffered().use { output ->
                        streamCrypto.decryptStream(key, input, output)
                    }
                }
            } else {
                source.copyTo(target, overwrite = true)
            }
        }.onFailure { failure ->
            SafeLog.w(TAG, "Preview copy failed for ${file.id}, encrypted=${file.isEncrypted}", failure)
        }.isSuccess

        if (!success) {
            target.delete()
            return null
        }
        runCatching { telegramClient.deleteLocalCopy(file.remoteFileId ?: return@runCatching) }
        val now = System.currentTimeMillis()
        cacheDao.upsert(
            CacheEntryEntity(
                path = target.absolutePath,
                fileId = file.id,
                type = CacheEntryType.PREVIEW,
                sizeBytes = target.length(),
                encrypted = false,
                createdAt = now,
                lastAccessAt = now
            )
        )
        return target
    }

    private suspend fun dropOlderPreviews(fileId: String, current: File) {
        cacheDao.byFileId(fileId)
            .filter { it.type == CacheEntryType.PREVIEW && it.path != current.absolutePath }
            .forEach { entry ->
                File(entry.path).delete()
                cacheDao.delete(entry.path)
            }
    }

    companion object {
        private const val TAG = "PreviewContent"
        private const val MAX_FILE_NAME_BYTES = 255
        private const val AUTO_PREVIEW_LIMIT = 10L * 1024 * 1024
        private const val TEXT_LIMIT = 256 * 1024
    }
}
