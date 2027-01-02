package com.drdisagree.teledrive.core.files

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.drdisagree.teledrive.core.common.SafeLog
import java.io.File

/**
 * Indexed media is deleted through MediaStore so the gallery entry goes too; on Android 11+ that
 * may need a confirmation, returned as an IntentSender.
 */
class MediaStoreLocalCopyDeleter(
    private val context: Context
) : LocalCopyDeleter {

    override fun delete(paths: List<String>): LocalCleanup {
        if (paths.isEmpty()) return LocalCleanup(0)

        val mediaUris = paths.mapNotNull { mediaUriFor(it, ::consentCollection) }
        if (needsUserConsent() && mediaUris.isNotEmpty()) {
            val request = runCatching {
                MediaStore.createDeleteRequest(
                    context.contentResolver,
                    mediaUris.take(CONSENT_BATCH)
                )
            }.getOrNull()
            if (request != null) return LocalCleanup(0, request.intentSender)
        }

        var deleted = 0
        for (path in paths) {
            if (deleteOne(path)) deleted++
        }

        return LocalCleanup(deleted)
    }

    override fun isGone(path: String): Boolean = !File(path).exists()

    private fun deleteOne(path: String): Boolean {
        val uri = mediaUriFor(path)
        if (uri != null) {
            val removed = runCatching {
                context.contentResolver.delete(uri, null, null) > 0
            }.getOrDefault(false)
            if (removed) return true
        }

        val file = File(path)
        if (!file.exists()) return file.parentFile?.canRead() == true

        return runCatching { file.delete() }.getOrDefault(false).also { success ->
            if (!success) SafeLog.d(TAG, "Local copy could not be removed")
        }
    }

    private fun mediaUriFor(
        path: String,
        collectionFor: (mediaType: Int) -> Uri? = { filesCollection() }
    ): Uri? = runCatching {
        context.contentResolver.query(
            filesCollection(),
            arrayOf(MediaStore.MediaColumns._ID, MediaStore.Files.FileColumns.MEDIA_TYPE),
            "${MediaStore.MediaColumns.DATA} = ?",
            arrayOf(path),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                collectionFor(cursor.getInt(1))
                    ?.let { ContentUris.withAppendedId(it, cursor.getLong(0)) }
            } else {
                null
            }
        }
    }.getOrNull()

    /** A delete request is rejected as a whole if any of its URIs is not in a media collection. */
    private fun consentCollection(mediaType: Int): Uri? = when (mediaType) {
        MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE ->
            MediaStore.Images.Media.getContentUri(externalVolume())

        MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO ->
            MediaStore.Video.Media.getContentUri(externalVolume())

        MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO ->
            MediaStore.Audio.Media.getContentUri(externalVolume())

        else -> null
    }

    private fun filesCollection(): Uri = MediaStore.Files.getContentUri(externalVolume())

    private fun externalVolume(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.VOLUME_EXTERNAL
        } else {
            LEGACY_EXTERNAL_VOLUME
        }

    override fun needsUserConsent(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()

    private companion object {
        const val TAG = "LocalCopyDeleter"
        const val CONSENT_BATCH = 500
        const val LEGACY_EXTERNAL_VOLUME = "external"
    }
}
