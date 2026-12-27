package com.drdisagree.teledrive.core.media

import kotlin.time.TimeSource

internal class ReadHead(var next: Long) {

    var window = START_WINDOW_BYTES
    var lastUse = TimeSource.Monotonic.markNow()

    companion object {
        const val START_WINDOW_BYTES = 4L * 1024 * 1024
    }
}
