package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.testing.unused
import java.io.File

internal class FakeDisk(
    private val total: Long,
    private val used: () -> Long
) : AppStoragePaths by unused() {

    override val filesDir: File = object : File(".") {
        override fun getTotalSpace(): Long = total

        override fun getUsableSpace(): Long = total - used()
    }
}
