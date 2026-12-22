package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderState
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderEntry
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderTombstone

/** Per folder the newer clock wins; a deletion beats any copy that is not newer than it. */
internal object FolderStateMerge {

    fun merge(
        local: List<RemoteFolderEntry>,
        localDeleted: List<RemoteFolderTombstone>,
        remote: RemoteFolderState?,
        keepDeletionsSince: Long
    ): RemoteFolderState {
        val newest = LinkedHashMap<String, RemoteFolderEntry>()
        remote?.folders.orEmpty().forEach { newest[it.id] = it }

        local.forEach { entry ->
            val other = newest[entry.id]
            if (other == null || wins(entry, over = other)) newest[entry.id] = entry
        }

        val deletions = (localDeleted + remote?.deleted.orEmpty())
            .groupBy { it.id }
            .map { (_, copies) ->
                val latest = copies.maxBy { it.deletedAt }
                latest.copy(mergedInto = latest.mergedInto ?: copies.firstNotNullOfOrNull { it.mergedInto })
            }
            .filter { it.deletedAt >= keepDeletionsSince }
            .filter { deletion ->
                val copy = newest[deletion.id] ?: return@filter true
                copy.clock <= deletion.deletedAt &&
                        !hasNewerDescendant(copy.id, deletion.deletedAt, newest.values)
            }
        val deletedIds = deletions.map { it.id }.toSet()

        val alive = newest.values.filter { it.id !in deletedIds }
        val aliveIds = alive.map { it.id }.toSet()
        val survivors = deletions.mapNotNull { deletion -> deletion.mergedInto?.let { deletion.id to it } }.toMap()

        val folders = alive.map { entry ->
            val parentId = entry.parentId
            if (parentId != null && parentId !in aliveIds) {
                entry.copy(parentId = survivorOf(parentId, survivors, aliveIds))
            } else {
                entry
            }
        }

        return RemoteFolderState(folders = folders, deleted = deletions)
    }

    private fun survivorOf(folderId: String, survivors: Map<String, String>, aliveIds: Set<String>): String? {
        var current = survivors[folderId] ?: return null
        repeat(MAX_DEPTH) {
            if (current in aliveIds) return current
            current = survivors[current] ?: return null
        }

        return null
    }

    private fun wins(local: RemoteFolderEntry, over: RemoteFolderEntry): Boolean = when {
        local.clock != over.clock -> local.clock > over.clock
        else -> local.parentId != null || over.parentId == null
    }

    private fun hasNewerDescendant(
        folderId: String,
        deletedAt: Long,
        all: Collection<RemoteFolderEntry>
    ): Boolean {
        var frontier = setOf(folderId)
        var guard = 0

        while (frontier.isNotEmpty() && guard++ < MAX_DEPTH) {
            val children = all.filter { it.parentId in frontier || it.preTrashParentId in frontier }
            if (children.any { it.clock > deletedAt }) return true
            frontier = children.mapTo(mutableSetOf()) { it.id }
        }

        return false
    }

    private const val MAX_DEPTH = 64
}
