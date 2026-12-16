package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.data.local.dao.BranchBackup
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.Exclusion
import com.drdisagree.teledrive.domain.usecase.EvaluateExclusionsUseCase
import com.drdisagree.teledrive.domain.usecase.ExclusionCandidate

internal enum class Marker { DONE, PENDING, EXCLUDED, ACTIVE, QUEUED }
internal data class BranchStatus(val marker: Marker, val count: Int)
internal data class BackupSnapshot(
    val drive: Long? = null,
    val rules: List<Exclusion> = emptyList(),
    val folders: Map<String, BranchStatus> = emptyMap()
)

private val evaluate = EvaluateExclusionsUseCase()

private fun classify(path: String, bytes: Long, mime: String, state: BackupState?, rules: List<Exclusion>): Marker {
    val candidate = ExclusionCandidate(path, bytes, mime, path.substringAfterLast('/').startsWith('.'))
    return when {
        evaluate(candidate, rules) -> Marker.EXCLUDED
        state == BackupState.UPLOADING -> Marker.ACTIVE
        state == BackupState.QUEUED -> Marker.QUEUED
        state == BackupState.BACKED_UP -> Marker.DONE
        else -> Marker.PENDING
    }
}

internal fun DriveFile.marker(rules: List<Exclusion>): Marker? {
    if (hasRemoteCopy || remoteFileId != null || backupState == BackupState.BACKED_UP) return Marker.DONE
    return localPath?.let { classify(it, sizeBytes, mimeType, backupState, rules) }
}

internal fun backupSnapshot(drive: Long, rows: List<BranchBackup>, rules: List<Exclusion>): BackupSnapshot {
    val counts = mutableMapOf<String, IntArray>()
    for (row in rows) {
        val path = row.path
        val marker = if (path == null) Marker.DONE else
            classify(path, row.bytes ?: 0L, row.mime.orEmpty(), row.state, rules)
        counts.getOrPut(row.root) { IntArray(Marker.entries.size) }[marker.ordinal]++
    }
    return BackupSnapshot(drive, rules, counts.mapValues { (_, values) ->
        val marker = when {
            values[Marker.PENDING.ordinal] > 0 -> Marker.PENDING
            values[Marker.ACTIVE.ordinal] > 0 -> Marker.ACTIVE
            values[Marker.QUEUED.ordinal] > 0 -> Marker.QUEUED
            values[Marker.DONE.ordinal] > 0 -> Marker.DONE
            else -> Marker.EXCLUDED
        }
        BranchStatus(marker, values[Marker.PENDING.ordinal])
    })
}
