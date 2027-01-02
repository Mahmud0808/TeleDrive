package com.drdisagree.teledrive.core.update

import java.io.Closeable
import java.io.InputStream

class UpdateHttpResponse(
    val statusCode: Int,
    val location: String?,
    val contentLength: Long,
    val body: InputStream,
    private val onClose: () -> Unit
) : Closeable {
    override fun close() = onClose()
}
