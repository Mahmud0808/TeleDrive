package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.dao.FolderLink
import com.drdisagree.teledrive.data.local.dao.FolderSize
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart

internal class FolderSizes(
    private val fileDao: FileDao,
    private val folderDao: FolderDao
) {

    private val latest = ConcurrentHashMap<FolderSizeScope, Map<String, Long>>()

    fun observe(scope: FolderSizeScope): Flow<Map<String, Long>> = combine(
        fileDao.observeFolderSizes(scope.chatId, scope.showHidden, scope.showArchived),
        folderDao.observeLinks(scope.chatId, scope.showHidden, scope.showArchived),
        ::withSubfolders
    )
        .onEach { latest[scope] = it }
        .onStart { latest[scope]?.let { emit(it) } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    private fun withSubfolders(
        sizes: List<FolderSize>,
        links: List<FolderLink>
    ): Map<String, Long> {
        val parents = links.associate { it.id to it.parentId }
        val totals = mutableMapOf<String, Long>()

        for (size in sizes) {
            val counted = mutableSetOf<String>()
            var current: String? = size.folderId

            while (current != null && current in parents && counted.add(current)) {
                totals[current] = (totals[current] ?: 0L) + size.sizeBytes
                current = parents[current]
            }
        }

        return totals
    }
}
