package com.drdisagree.teledrive.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

fun interface ImagePicker {

    fun pick(onPicked: (PickResult) -> Unit)
}

val LocalImagePicker = staticCompositionLocalOf<ImagePicker> {
    error("ImagePicker is not provided")
}
