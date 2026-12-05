package com.drdisagree.teledrive.core.files

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager

class WorkSpaceCleanupScheduler(
    private val context: Context
) : SpaceCleanupScheduler {

    override fun freeUpSpace() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            FreeUpSpaceWorker.UNIQUE_NAME,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<FreeUpSpaceWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
        )
    }
}
