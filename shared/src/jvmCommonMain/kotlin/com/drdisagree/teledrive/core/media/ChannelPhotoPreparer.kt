package com.drdisagree.teledrive.core.media

import java.io.File

interface ChannelPhotoPreparer {

    fun prepare(source: File, target: File): Boolean

    fun encode(pixels: IntArray, width: Int, height: Int, target: File): Boolean

    companion object {
        const val SIZE = 640
        const val JPEG_QUALITY = 90
    }
}
