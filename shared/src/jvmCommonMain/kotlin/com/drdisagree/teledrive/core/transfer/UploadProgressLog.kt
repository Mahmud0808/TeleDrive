package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.common.SafeLog

class UploadProgressLog(
    private var lastBytes: Long,
    private val sizeBytes: Long
) {

    fun report(bytes: Long): Boolean {
        val wentBack = lastBytes - bytes > RESUME_MARGIN_BYTES
        if (wentBack) {
            SafeLog.w(TAG, "Upload went back from $lastBytes to $bytes of $sizeBytes bytes")
        }

        lastBytes = bytes
        return wentBack
    }

    private companion object {
        const val TAG = "UploadProgress"
        const val RESUME_MARGIN_BYTES = 4L * 1024 * 1024
    }
}
