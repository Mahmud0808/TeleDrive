package com.drdisagree.teledrive.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object FolderIcons {

    val icons: List<Pair<String, ImageVector>> = listOf(
        "folder" to Icons.Filled.Folder,
        "photo" to Icons.Filled.Photo,
        "movie" to Icons.Filled.Movie,
        "music" to Icons.Filled.MusicNote,
        "document" to Icons.Filled.Description,
        "archive" to Icons.Filled.Archive,
        "work" to Icons.Filled.Work,
        "school" to Icons.Filled.School,
        "code" to Icons.Filled.Code,
        "download" to Icons.Filled.Download,
        "home" to Icons.Filled.Home,
        "travel" to Icons.Filled.Flight,
        "favorite" to Icons.Filled.Favorite,
        "star" to Icons.Filled.Star,
        "cloud" to Icons.Filled.Cloud,
        "lock" to Icons.Filled.Lock,
        "book" to Icons.AutoMirrored.Filled.MenuBook,
        "pdf" to Icons.Filled.PictureAsPdf,
        "spreadsheet" to Icons.Filled.TableChart,
        "slides" to Icons.Filled.Slideshow,
        "apps" to Icons.Filled.Android,
        "games" to Icons.Filled.SportsEsports
    )

    val colors: List<Color> = listOf(
        Color(0xFF1E88E5),
        Color(0xFF8E24AA),
        Color(0xFFD81B60),
        Color(0xFFE53935),
        Color(0xFFEF6C00),
        Color(0xFFFDD835),
        Color(0xFF43A047),
        Color(0xFF00897B),
        Color(0xFF6D4C41),
        Color(0xFF546E7A)
    )

    fun keyOf(iconIndex: Int, colorIndex: Int?): String? = when {
        iconIndex == 0 && colorIndex == null -> null
        colorIndex == null -> icons[iconIndex].first
        else -> "${icons[iconIndex].first}$SEPARATOR$colorIndex"
    }

    fun indicesOf(key: String?): Pair<Int, Int?>? {
        val parts = key?.split(SEPARATOR) ?: return null
        val iconIndex = icons.indexOfFirst { it.first == parts[0] }.takeIf { it >= 0 } ?: return null
        val colorIndex = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in colors.indices }

        return iconIndex to colorIndex
    }

    fun styleOf(key: String?): FolderIconStyle? =
        indicesOf(key)?.let { (icon, color) ->
            FolderIconStyle(icons[icon].second, color?.let { colors[it] })
        }

    private const val SEPARATOR = ":"
}
