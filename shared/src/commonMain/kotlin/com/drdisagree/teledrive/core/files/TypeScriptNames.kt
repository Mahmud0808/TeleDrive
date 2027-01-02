package com.drdisagree.teledrive.core.files

object TypeScriptNames {

    private val extensions = setOf("ts", "mts")

    fun matches(fileName: String): Boolean =
        fileName.substringAfterLast('.', "").lowercase() in extensions

    fun keepingText(known: String?, incoming: String): String =
        known?.takeIf { incoming == MimeTypes.TRANSPORT_STREAM && MimeTypes.isText(it) } ?: incoming
}
