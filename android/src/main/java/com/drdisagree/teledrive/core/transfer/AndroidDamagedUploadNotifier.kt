package com.drdisagree.teledrive.core.transfer

import android.content.Context
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications

class AndroidDamagedUploadNotifier(
    private val context: Context,
    private val damagedUploads: DamagedUploads,
    private val appNotifications: AppNotifications,
    private val driveLabels: DriveLabels
) : DamagedUploadNotifier {

    override suspend fun report(fileName: String, chatId: Long?) {
        if (damagedUploads.isShown) {
            damagedUploads.add(fileName)
        } else {
            appNotifications.notifyFailure(
                title = driveLabels.titled(
                    context.getString(R.string.notification_upload_damaged),
                    chatId
                ),
                message = fileName,
                chatId = chatId
            )
        }
    }
}
