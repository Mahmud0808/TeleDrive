package com.drdisagree.teledrive.presentation.collection

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.drdisagree.teledrive.presentation.gallery.GalleryScreen
import kotlinx.serialization.Serializable
import com.drdisagree.teledrive.presentation.preview.PreviewSequence
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.album_not_in_folder
import com.drdisagree.teledrive.resources.collection_hidden_title
import com.drdisagree.teledrive.resources.nav_files
import com.drdisagree.teledrive.resources.nav_gallery
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HiddenSections(
    onBack: () -> Unit,
    onOpenFile: (String, PreviewSequence) -> Unit,
    files: @Composable () -> Unit
) {
    var gallery by rememberSaveable { mutableStateOf(false) }
    val sections = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PrimaryTabRow(selectedTabIndex = if (gallery) 1 else 0) {
            Tab(!gallery, { gallery = false }, text = { Text(stringResource(Res.string.nav_files)) })
            Tab(gallery, { gallery = true }, text = { Text(stringResource(Res.string.nav_gallery)) })
        }
        Box(Modifier.weight(1f)) {
            sections.SaveableStateProvider(if (gallery) "gallery" else "files") {
                if (gallery) HiddenGallery(onBack, onOpenFile) else files()
            }
        }
    }
}

@Serializable
internal data class HiddenGalleryRoute(val folderId: String?, val title: String, val overview: Boolean)

/** Keep album navigation inside the collection, with its own GalleryViewModel per entry. */
@Composable
private fun HiddenGallery(onBack: () -> Unit, onOpenFile: (String, PreviewSequence) -> Unit) {
    val albums = rememberNavController()
    val title = stringResource(Res.string.collection_hidden_title)
    val unfiled = stringResource(Res.string.album_not_in_folder)
    NavHost(albums, startDestination = HiddenGalleryRoute(null, title, overview = true)) {
        composable<HiddenGalleryRoute> {
            GalleryScreen(
                onOpenFile = onOpenFile,
                onOpenAlbum = { album ->
                    albums.navigate(HiddenGalleryRoute(album.folderId, album.name ?: unfiled, overview = false))
                },
                onOpenFolder = null,
                onBack = {
                    if (albums.previousBackStackEntry == null) onBack() else albums.popBackStack()
                }
            )
        }
    }
}
