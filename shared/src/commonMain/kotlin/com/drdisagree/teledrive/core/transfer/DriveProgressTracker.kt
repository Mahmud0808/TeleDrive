package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType

class DriveProgressTracker {

    private val seen = mutableMapOf<String, TransferEntity>()
    private val idleUpdates = linkedMapOf<Long?, Int>()

    fun update(active: List<TransferEntity>, openChatId: Long?): List<DriveTransferProgress> {
        active.forEach { seen[it.id] = it }

        val rowsByDrive = active.groupBy { it.chatId ?: openChatId }
        val runningDrives = rowsByDrive
            .filterValues { rows -> rows.any { it.state == TransferState.RUNNING } }
            .keys

        idleUpdates.keys.retainAll(rowsByDrive.keys)
        idleUpdates.keys.toList().forEach { idleUpdates[it] = idleUpdates.getValue(it) + 1 }
        runningDrives.forEach { idleUpdates[it] = 0 }
        idleUpdates.values.removeAll { it >= MAX_IDLE_UPDATES }

        val seenByDrive = seen.values.groupBy { it.chatId ?: openChatId }

        return idleUpdates.keys.map { chatId ->
            progressOf(chatId, rowsByDrive.getValue(chatId), seenByDrive.getValue(chatId))
        }
    }

    private fun progressOf(
        chatId: Long?,
        active: List<TransferEntity>,
        seen: List<TransferEntity>
    ): DriveTransferProgress {
        val running = active.filter { it.state == TransferState.RUNNING }
        val activeIds = active.mapTo(HashSet()) { it.id }
        val finished = seen.filter { it.id !in activeIds }

        val totalBytes = seen.sumOf { it.sizeBytes }
        val doneBytes = finished.sumOf { it.sizeBytes } +
                running.sumOf { it.transferredBytes.coerceAtMost(it.sizeBytes) }

        return DriveTransferProgress(
            chatId = chatId,
            position = (finished.size + 1).coerceAtMost(seen.size),
            total = seen.size,
            percent = if (totalBytes > 0) (doneBytes * PERCENT / totalBytes).toInt() else 0,
            speedBytesPerSecond = running.sumOf { it.speedBytesPerSecond },
            currentName = (running.firstOrNull() ?: active.first()).displayName,
            runningCount = running.size,
            uploading = active.any { it.type.isUpload },
            downloading = active.any { !it.type.isUpload }
        )
    }

    private val TransferType.isUpload: Boolean
        get() = this == TransferType.UPLOAD || this == TransferType.BACKUP

    private companion object {
        const val MAX_IDLE_UPDATES = 3
        const val PERCENT = 100
    }
}
