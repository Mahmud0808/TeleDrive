package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.repository.TrashRepository

class GuardedTrashRepository(
    private val trash: TrashRepositoryImpl,
    private val guard: DriveEditGuard
) : TrashRepository by trash {

    override suspend fun moveFilesToTrash(ids: List<String>): AppResult<Unit> =
        guard.edit { trash.moveFilesToTrash(ids) }

    override suspend fun moveFolderToTrash(id: String): AppResult<Unit> =
        guard.edit { trash.moveFolderToTrash(id) }

    override suspend fun restoreFiles(ids: List<String>): AppResult<Unit> =
        guard.edit { trash.restoreFiles(ids) }

    override suspend fun restoreFolder(id: String): AppResult<Unit> =
        guard.edit { trash.restoreFolder(id) }

    override suspend fun deleteFilesPermanently(ids: List<String>): AppResult<Unit> =
        guard.edit { trash.deleteFilesPermanently(ids) }

    override suspend fun deleteFolderPermanently(id: String): AppResult<Unit> =
        guard.edit { trash.deleteFolderPermanently(id) }

    override suspend fun emptyTrash(): AppResult<Unit> =
        guard.edit { trash.emptyTrash() }

    override suspend fun repairTrashTree() {
        if (guard.allowsEditing()) trash.repairTrashTree()
    }
}
