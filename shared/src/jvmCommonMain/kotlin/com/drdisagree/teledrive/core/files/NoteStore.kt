package com.drdisagree.teledrive.core.files

import java.io.File

class NoteStore(
    private val storagePaths: AppStoragePaths
) {

    fun write(name: String, body: String, existingPath: String?): File {
        val directory = directory().apply { mkdirs() }
        val current = existingPath?.let(::File)?.takeIf { it.parentFile == directory }
        val target = freeFile(directory, name, current)

        if (current != null && current.name != target.name) current.renameTo(target)
        target.writeText(body)

        return target
    }

    private fun freeFile(directory: File, name: String, current: File?): File {
        val isTaken = { candidate: String ->
            val file = File(directory, candidate)
            file != current && file.exists()
        }
        if (!isTaken(name)) return File(directory, name)

        val numbered = FileNameUtils.fitBytes(name, MAX_NUMBERED_BYTES)
        return File(directory, FileNameUtils.uniqueName(numbered, isTaken))
    }

    fun read(path: String): String? = File(path).takeIf { it.isFile }?.readText()

    fun holds(path: String): Boolean = File(path).parentFile == directory()

    fun fileName(title: String): String {
        val safe = FileNameUtils.sanitize(title.trim().ifEmpty { UNTITLED })
        val name = if (safe.endsWith(EXTENSION, ignoreCase = true)) safe else "$safe$EXTENSION"
        if (name.encodeToByteArray().size <= MAX_FILE_NAME_BYTES) return name

        // Different long titles can be cut to the same text, so a code from the full title keeps them apart.
        val code = "-" + Hashing.sha256(title.trim().byteInputStream()).orEmpty().take(CODE_LENGTH)
        val cut = FileNameUtils.fitBytes(name, MAX_FILE_NAME_BYTES - code.length)
        return FileNameUtils.baseNameOf(cut) + code + EXTENSION
    }

    private fun directory() = File(storagePaths.filesDir, NOTE_DIR)

    private companion object {
        const val MAX_NUMBERED_BYTES = 240
        const val NOTE_DIR = "notes"
        const val EXTENSION = ".md"
        const val UNTITLED = "Note"
        const val MAX_FILE_NAME_BYTES = 255
        const val CODE_LENGTH = 8
    }
}
