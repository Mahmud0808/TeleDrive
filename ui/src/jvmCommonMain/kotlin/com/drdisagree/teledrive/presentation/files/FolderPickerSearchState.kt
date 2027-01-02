package com.drdisagree.teledrive.presentation.files

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.drdisagree.teledrive.presentation.components.FolderSearchHit

internal class FolderPickerSearchState {
    var searching by mutableStateOf(false)
    var query by mutableStateOf("")
    var results by mutableStateOf<List<FolderSearchHit>>(emptyList())
    var loading by mutableStateOf(false)

    val trimmedQuery: String
        get() = query.trim()

    fun onQueryChange(next: String) {
        val nextTrimmed = next.trim()
        val changed = nextTrimmed != trimmedQuery
        query = next

        if (changed) {
            results = emptyList()
            loading = searching && nextTrimmed.isNotEmpty()
        }
    }

    fun onSearchingChange(active: Boolean) {
        searching = active
        if (!active) clear()
    }

    fun clear() {
        searching = false
        query = ""
        results = emptyList()
        loading = false
    }
}
