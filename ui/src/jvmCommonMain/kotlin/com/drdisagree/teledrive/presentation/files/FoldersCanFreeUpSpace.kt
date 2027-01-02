package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.domain.repository.FileRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

@OptIn(ExperimentalCoroutinesApi::class)
internal fun FileRepository.foldersCanFreeUpSpace(folderIds: Flow<Set<String>>): Flow<Boolean> = folderIds
    .flatMapLatest { ids ->
        flow {
            emit(false)

            val fileIds = ids.flatMap { fileIdsInTree(it) }
            if (fileIds.isEmpty()) return@flow

            emit(
                getFiles(fileIds).any { file ->
                    file.hasRemoteCopy && file.localPath?.let { File(it).exists() } == true
                }
            )
        }
    }
    .flowOn(Dispatchers.IO)
