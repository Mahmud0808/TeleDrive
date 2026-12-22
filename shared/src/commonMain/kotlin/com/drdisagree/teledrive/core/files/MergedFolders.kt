package com.drdisagree.teledrive.core.files

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class MergedFolders {

    private val survivors = MutableStateFlow<Map<String, String>>(emptyMap())

    fun record(mergedId: String, survivorId: String) {
        survivors.update { it + (mergedId to survivorId) }
    }

    fun survivorOf(folderId: String): String? {
        val map = survivors.value
        var current = map[folderId] ?: return null

        repeat(MAX_HOPS) {
            current = map[current] ?: return current
        }

        return current
    }

    private companion object {
        const val MAX_HOPS = 64
    }
}
