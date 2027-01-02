package com.drdisagree.teledrive.core.update

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import com.drdisagree.teledrive.core.common.SafeLog
import java.io.File

class AndroidUpdateInstaller(
    private val context: Context
) : UpdateInstaller {

    override val quitsOnInstall: Boolean = false

    override fun detectTarget(): InstallTarget =
        InstallTarget.Android(Build.SUPPORTED_ABIS.toList())

    override fun install(filePath: String, target: InstallTarget): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            File(filePath)
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.onFailure {
        SafeLog.w(TAG, "Android installer launch failed", it)
    }

    private companion object {
        const val TAG = "AndroidUpdateInstaller"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
