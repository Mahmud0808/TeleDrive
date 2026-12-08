package com.drdisagree.teledrive.presentation.preview.document

enum class DocumentFormat(vararg val extensions: String) {
    DOCX("docx", "docm", "dotx", "dotm"),
    ODT("odt", "ott"),
    PPTX("pptx", "pptm", "ppsx", "ppsm", "potx"),
    ODP("odp", "otp"),
    XLSX("xlsx", "xlsm", "xltx", "xltm"),
    ODS("ods", "ots"),
    CSV("csv"),
    TSV("tsv", "tab"),
    EPUB("epub"),
    RTF("rtf");

    companion object {
        fun of(fileName: String): DocumentFormat? {
            val extension = fileName.substringAfterLast('.', "").lowercase()
            if (extension.isEmpty()) return null
            return entries.firstOrNull { extension in it.extensions }
        }
    }
}
