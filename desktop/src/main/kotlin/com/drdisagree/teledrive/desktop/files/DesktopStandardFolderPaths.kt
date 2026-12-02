package com.drdisagree.teledrive.desktop.files

import com.drdisagree.teledrive.presentation.platform.StandardFolderPaths
import java.io.File

class DesktopStandardFolderPaths : StandardFolderPaths {

    private val home = File(System.getProperty("user.home").orEmpty())

    override val camera: String? = null

    override val pictures: String?
        get() = existing(PICTURES)

    override val movies: String?
        get() = existing(VIDEOS) ?: existing(MOVIES)

    val documents: String?
        get() = existing(DOCUMENTS)

    val downloads: String?
        get() = existing(DOWNLOADS)

    private fun existing(name: String): String? =
        File(home, name).takeIf { it.isDirectory }?.absolutePath

    private companion object {
        const val PICTURES = "Pictures"
        const val VIDEOS = "Videos"
        const val MOVIES = "Movies"
        const val DOCUMENTS = "Documents"
        const val DOWNLOADS = "Downloads"
    }
}
