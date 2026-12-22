package com.drdisagree.teledrive.desktop.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.drdisagree.teledrive.core.common.SafeLog
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.animatedimage.AnimatedImage
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data

private const val TAG = "AnimatedGif"
private const val GIF_MIME = "image/gif"

@Composable
internal fun rememberAnimatedGif(model: Any, mimeType: String): AnimatedImage? {
    val image by produceState<AnimatedImage?>(null, model, mimeType) {
        if (!mimeType.equals(GIF_MIME, ignoreCase = true)) return@produceState

        value = withContext(Dispatchers.IO) {
            runCatching { decodeAnimatedGif(model) }
                .onFailure { SafeLog.w(TAG, "GIF decode failed", it) }
                .getOrNull()
        }

        awaitDispose { value?.codec?.close() }
    }

    return image
}

internal fun decodeAnimatedGif(model: Any): AnimatedImage? {
    val bytes = when (model) {
        is File -> model.readBytes()
        is ByteArray -> model
        else -> return null
    }

    val codec = Codec.makeFromData(Data.makeFromBytes(bytes))
    if (codec.frameCount < 2) {
        codec.close()
        return null
    }

    return AnimatedImage(codec)
}
