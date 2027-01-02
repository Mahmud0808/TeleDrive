package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.FileMimeTypes
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.domain.model.FileCategory
import java.io.File

class FileTypeRepair(private val fileDao: FileDao) {

    suspend fun run() {
        val repaired = repairTypeScript() + repairSourceCode()

        if (repaired > 0) SafeLog.d(TAG, "Changed $repaired source files from media to text")
    }

    private suspend fun repairTypeScript(): Int {
        val ids = fileDao.localTransportStreams()
            .filter { FileMimeTypes.isTypeScript(File(it.localPath), it.name) }
            .map { it.id }

        ids.chunked(SQL_BATCH).forEach { fileDao.setType(it, MimeTypes.PLAIN_TEXT, TEXT_CATEGORY) }
        return ids.size
    }

    private suspend fun repairSourceCode(): Int =
        fileDao.replaceType(SOURCE_CODE_AS_MEDIA, MimeTypes.PLAIN_TEXT, TEXT_CATEGORY)

    private companion object {
        const val TAG = "FileTypeRepair"
        const val SQL_BATCH = 500
        val TEXT_CATEGORY = FileCategory.fromMimeType(MimeTypes.PLAIN_TEXT)
        val SOURCE_CODE_AS_MEDIA = listOf("video/gl", "video/dl", "audio/csound")
    }
}
