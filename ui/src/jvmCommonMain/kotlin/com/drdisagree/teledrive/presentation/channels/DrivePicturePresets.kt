package com.drdisagree.teledrive.presentation.channels

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

internal object DrivePicturePresets {

    val icons: List<ImageVector> = listOf(
        Icons.Filled.Folder,
        Icons.Filled.Photo,
        Icons.Filled.Movie,
        Icons.Filled.MusicNote,
        Icons.Filled.Description,
        Icons.Filled.Archive,
        Icons.Filled.Work,
        Icons.Filled.School,
        Icons.Filled.Favorite,
        Icons.Filled.Star,
        Icons.Filled.Cloud,
        Icons.Filled.Lock
    )

    val colors: List<Color> = listOf(
        Color(0xFF1E88E5),
        Color(0xFF8E24AA),
        Color(0xFFD81B60),
        Color(0xFFE53935),
        Color(0xFFEF6C00),
        Color(0xFF43A047),
        Color(0xFF00897B),
        Color(0xFF546E7A)
    )
}
