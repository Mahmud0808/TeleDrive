package com.drdisagree.teledrive.presentation.files

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

class FileClipboard {

    private val content = MutableStateFlow<CutItems?>(null)

    val items: StateFlow<CutItems?> = content.asStateFlow()

    fun cut(items: CutItems) {
        content.value = items
    }

    fun take(): CutItems? = content.getAndUpdate { null }
}
