package com.drdisagree.teledrive.data.repository

import android.content.Context
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.domain.repository.CacheRepository
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Rows point at messages in a channel the next account cannot read, so logging out leaves no index;
 * Telegram files stay untouched.
 *
 * Notes that never reached Telegram exist only on this device, so their bodies are copied into
 * Downloads before the note directory is cleared and the database that could name them is gone.
 */
class AndroidLocalDataWiper(
    private val context: Context,
    private val database: TeleDriveDatabase,
    private val cacheRepository: CacheRepository,
    private val fileDao: FileDao,
    private val downloadWriter: DownloadWriter
) : LocalDataWiper {

    override suspend fun wipe() {
        val rescued = runCatching { rescueUnsyncedNotes() }
            .onFailure { SafeLog.w(TAG, "Could not rescue unsynced notes", it) }
            .getOrDefault(false)

        runCatching { cacheRepository.clearAll() }
            .onFailure { SafeLog.w(TAG, "Cache clear failed during wipe", it) }

        runCatching { database.clearAllTables() }
            .onFailure { SafeLog.w(TAG, "Database clear failed during wipe", it) }

        for (name in APP_DIRECTORIES) {
            runCatching { File(context.filesDir, name).deleteRecursively() }
        }
        // The notes directory is only removed once its unsynced bodies are safe in Downloads.
        if (rescued) {
            runCatching { File(context.filesDir, NOTES_DIR).deleteRecursively() }
        }
        for (name in CACHE_DIRECTORIES) {
            runCatching { File(context.cacheDir, name).deleteRecursively() }
        }
        val cacheFiles: Array<File>? = context.cacheDir.listFiles()
        cacheFiles
            ?.filter { file: File -> file.name.startsWith(APK_PREVIEW_PREFIX) }
            ?.forEach { file: File -> file.delete() }
        SafeLog.d(TAG, "Local drive data cleared")
    }

    private suspend fun rescueUnsyncedNotes(): Boolean {
        val notes = runCatching { fileDao.localPathsWithoutRemoteCopy() }
            .getOrDefault(emptyList())
            .map(::File)
            .filter { it.isFile && it.parentFile?.name == NOTES_DIR }
            .sortedBy { it.name }
        if (notes.isEmpty()) return true

        val body = buildString {
            appendLine("# TeleDrive notes that had not been uploaded yet")
            appendLine()
            appendLine("Saved by the app when the account was removed from this device.")
            notes.forEach { file ->
                appendLine()
                appendLine("## ${file.name}")
                appendLine()
                appendLine(runCatching { file.readText() }.getOrDefault(""))
            }
        }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val written = runCatching {
            downloadWriter.write(
                fileName = "TeleDrive-notes-$stamp.md",
                mimeType = "text/markdown",
                folderPath = NOTES_EXPORT_FOLDER
            ) { output -> output.write(body.toByteArray(Charsets.UTF_8)) }
        }.onFailure { SafeLog.w(TAG, "Note rescue copy failed", it) }.getOrNull()
        if (written != null) SafeLog.d(TAG, "Rescued ${notes.size} unsynced note(s) to Downloads")
        return written != null
    }

    private companion object {
        const val TAG = "LocalDataWiper"

        const val NOTES_DIR = "notes"
        const val NOTES_EXPORT_FOLDER = "TeleDrive-notes"
        const val APK_PREVIEW_PREFIX = "apk-preview-"

        /** Import staging and generated previews; the key store is left alone. */
        val APP_DIRECTORIES = listOf("imports", "previews", "logs", "drive-photos")
        val CACHE_DIRECTORIES = listOf(
            "upload-thumbs",
            "thumbnail-sources",
            "previews",
            "share-tmp",
            "staging",
            "teledrive-log.txt"
        )
    }
}
