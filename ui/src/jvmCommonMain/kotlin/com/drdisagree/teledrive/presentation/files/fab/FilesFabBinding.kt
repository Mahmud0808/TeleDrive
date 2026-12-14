package com.drdisagree.teledrive.presentation.files.fab

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

@Stable
class FilesFabBinding {
    var visible by mutableStateOf(true)
    var lift by mutableStateOf(0.dp)
    var onAddFiles: () -> Unit = {}
    var onAddFolder: () -> Unit = {}
    var onNewNote: () -> Unit = {}
}
