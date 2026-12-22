package com.drdisagree.teledrive.desktop.files

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.SpaceCleanupScheduler
import com.drdisagree.teledrive.domain.repository.FileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DesktopSpaceCleanupScheduler(
    private val fileRepository: FileRepository,
    dispatchers: DispatcherProvider
) : SpaceCleanupScheduler {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private var running: Job? = null

    @Synchronized
    override fun freeUpSpace() {
        if (running?.isActive == true) return

        running = scope.launch {
            while (isActive) {
                val result = fileRepository.freeUpSpace()
                if (result !is AppResult.Success) return@launch
                if (result.value.deletedCount == 0) return@launch
            }
        }
    }
}
