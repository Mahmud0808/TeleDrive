package com.drdisagree.teledrive.presentation.files.fab

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

@Stable
class FilesFabState {
    var expanded by mutableStateOf(false)
    var binding by mutableStateOf<FilesFabBinding?>(null)
        private set

    fun claim(owner: FilesFabBinding) {
        binding = owner
    }

    fun release(owner: FilesFabBinding) {
        if (binding !== owner) return
        binding = null
        expanded = false
    }
}
