package com.drdisagree.teledrive.presentation

import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Point
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.core.media.MediaSourceFactory
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.repository.FileRepository
import java.io.File
import java.io.FileNotFoundException
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

/**
 * Shows the TeleDrive cloud photos and videos in the system file picker (Files app,
 * upload dialogs in browsers and chat apps). A file is fetched only when it is opened.
 */
class CloudDocumentsProvider : DocumentsProvider() {
    private val files: FileRepository get() = GlobalContext.get().get()
    private val sources: MediaSourceFactory get() = GlobalContext.get().get()
    private val server: LocalStreamServer get() = GlobalContext.get().get()
    private val telegram: TelegramClient get() = GlobalContext.get().get()

    private val rootColumns = arrayOf(
        Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_TITLE, Root.COLUMN_SUMMARY,
        Root.COLUMN_ICON, Root.COLUMN_FLAGS, Root.COLUMN_MIME_TYPES
    )
    private val docColumns = arrayOf(
        Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
        Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS
    )

    override fun onCreate() = true

    private fun month(ms: Long): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(ms))
    private fun monthName(m: String): String = runCatching {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(SimpleDateFormat("yyyy-MM", Locale.US).parse(m)!!)
    }.getOrDefault(m)

    private fun cloud(category: FileCategory? = null): List<DriveFile> = runBlocking {
        files.observeFiles(FileQuerySpec(categories = listOfNotNull(
            category ?: FileCategory.IMAGE, if (category == null) FileCategory.VIDEO else null
        ))).first()
    }.filter { it.messageId != null && !it.isHidden && it.trashedAt == null }
        .distinctBy { it.sizeBytes }
        .sortedByDescending { it.modifiedAt }

    private fun find(documentId: String): DriveFile? = runBlocking {
        files.getFiles(listOf(documentId.removePrefix("f:"))).firstOrNull()
    }

    private fun MatrixCursor.folder(id: String, name: String) = newRow()
        .add(Document.COLUMN_DOCUMENT_ID, id)
        .add(Document.COLUMN_DISPLAY_NAME, name)
        .add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
        .add(Document.COLUMN_FLAGS, 0)

    private fun MatrixCursor.file(f: DriveFile) = newRow()
        .add(Document.COLUMN_DOCUMENT_ID, "f:${f.id}")
        .add(Document.COLUMN_DISPLAY_NAME, f.name)
        .add(Document.COLUMN_MIME_TYPE, f.mimeType)
        .add(Document.COLUMN_SIZE, f.sizeBytes)
        .add(Document.COLUMN_LAST_MODIFIED, f.modifiedAt)
        .add(Document.COLUMN_FLAGS, Document.FLAG_SUPPORTS_THUMBNAIL)

    override fun queryRoots(projection: Array<out String>?): Cursor =
        MatrixCursor(projection ?: rootColumns).apply {
            newRow().add(Root.COLUMN_ROOT_ID, "gallery")
                .add(Root.COLUMN_DOCUMENT_ID, "root")
                .add(Root.COLUMN_TITLE, "Gallery")
                .add(Root.COLUMN_SUMMARY, "TeleDrive cloud")
                .add(Root.COLUMN_ICON, R.drawable.ic_g_cloud)
                .add(Root.COLUMN_FLAGS, 0)
                .add(Root.COLUMN_MIME_TYPES, "image/*\nvideo/*")
        }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor =
        MatrixCursor(projection ?: docColumns).apply {
            when (documentId) {
                "root" -> folder("root", "Gallery")
                "photos" -> folder("photos", "Photos")
                "videos" -> folder("videos", "Videos")
                else -> if (documentId.startsWith("photos/") || documentId.startsWith("videos/"))
                    folder(documentId, monthName(documentId.substringAfter('/')))
                else file(find(documentId) ?: throw FileNotFoundException(documentId))
            }
        }

    override fun queryChildDocuments(
        parentDocumentId: String, projection: Array<out String>?, sortOrder: String?
    ): Cursor = MatrixCursor(projection ?: docColumns).apply {
        when (parentDocumentId) {
            "root" -> { folder("photos", "Photos"); folder("videos", "Videos") }
            "photos", "videos" -> {
                val category = if (parentDocumentId == "photos") FileCategory.IMAGE else FileCategory.VIDEO
                cloud(category).groupBy { month(it.modifiedAt) }.forEach { (m, list) ->
                    folder("$parentDocumentId/$m", "${monthName(m)} (${list.size})")
                }
            }
            else -> {
                val category = if (parentDocumentId.startsWith("photos/")) FileCategory.IMAGE else FileCategory.VIDEO
                val m = parentDocumentId.substringAfter('/')
                cloud(category).filter { month(it.modifiedAt) == m }.forEach { file(it) }
            }
        }
    }

    override fun openDocument(
        documentId: String, mode: String, signal: CancellationSignal?
    ): ParcelFileDescriptor {
        val file = find(documentId) ?: throw FileNotFoundException(documentId)
        // Same temporary folder as sharing, so the daily cleanup also removes these copies
        val folder = File(context!!.cacheDir, "share/${file.id.replace('/', '_')}")
        val target = File(folder, file.name.replace('/', '_'))
        if (target.length() != file.sizeBytes) runBlocking(Dispatchers.IO) {
            val partial = File(folder, target.name + ".part")
            try {
                val source = sources.sourceFor(file) ?: throw FileNotFoundException("not synced yet")
                val url = server.serve(file.name, file.mimeType, source)
                folder.mkdirs()
                URL(url).openStream().use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            signal?.throwIfCanceled()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                        }
                    }
                }
                check(partial.length() == file.sizeBytes) { "incomplete download" }
                partial.renameTo(target)
            } finally {
                partial.delete()
            }
        }
        target.setLastModified(System.currentTimeMillis())
        return ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun openDocumentThumbnail(
        documentId: String, sizeHint: Point, signal: CancellationSignal?
    ): AssetFileDescriptor {
        val file = find(documentId) ?: throw FileNotFoundException(documentId)
        val chat = file.chatId ?: throw FileNotFoundException("no thumbnail")
        val message = file.messageId ?: throw FileNotFoundException("no thumbnail")
        val bytes = runBlocking(Dispatchers.IO) { telegram.fetchThumbnail(chat, message) }
            ?: throw FileNotFoundException("no thumbnail")
        val target = File(context!!.cacheDir, "share/t_${file.id.replace('/', '_')}.jpg")
        target.parentFile?.mkdirs()
        target.writeBytes(bytes)
        return AssetFileDescriptor(
            ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY), 0, bytes.size.toLong()
        )
    }
}
