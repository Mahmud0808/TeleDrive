package com.drdisagree.teledrive.presentation.preview

data class PreviewMediaQueue(val ids: List<String> = emptyList()) {

    val hasMultiple: Boolean get() = ids.size > 1

    fun previousId(currentId: String): String? {
        val index = ids.indexOf(currentId)
        return if (index > 0) ids[index - 1] else null
    }

    fun nextId(currentId: String): String? {
        val index = ids.indexOf(currentId)
        return if (index in 0 until ids.lastIndex) ids[index + 1] else null
    }

    fun without(fileId: String): PreviewMediaQueue =
        if (fileId in ids) copy(ids = ids.filterNot { it == fileId }) else this
}
