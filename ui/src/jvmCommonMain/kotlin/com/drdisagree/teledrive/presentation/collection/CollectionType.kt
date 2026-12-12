package com.drdisagree.teledrive.presentation.collection

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.collection_archived_empty
import com.drdisagree.teledrive.resources.collection_archived_subtitle
import com.drdisagree.teledrive.resources.collection_archived_title
import com.drdisagree.teledrive.resources.collection_favorites_empty
import com.drdisagree.teledrive.resources.collection_favorites_subtitle
import com.drdisagree.teledrive.resources.collection_favorites_title
import com.drdisagree.teledrive.resources.collection_hidden_empty
import com.drdisagree.teledrive.resources.collection_hidden_subtitle
import com.drdisagree.teledrive.resources.collection_hidden_title
import com.drdisagree.teledrive.resources.collection_offline_empty
import com.drdisagree.teledrive.resources.collection_offline_subtitle
import com.drdisagree.teledrive.resources.collection_offline_title
import org.jetbrains.compose.resources.StringResource

enum class CollectionType(
    val titleRes: StringResource?,
    val subtitleRes: StringResource?,
    val icon: ImageVector,
    val emptyMessageRes: StringResource?,
    val plainTitle: String? = null,
    val plainSubtitle: String? = null,
    val plainEmptyMessage: String? = null
) {
    FAVORITES(
        titleRes = Res.string.collection_favorites_title,
        subtitleRes = Res.string.collection_favorites_subtitle,
        icon = Icons.Filled.Star,
        emptyMessageRes = Res.string.collection_favorites_empty
    ),
    AVAILABLE_OFFLINE(
        titleRes = Res.string.collection_offline_title,
        subtitleRes = Res.string.collection_offline_subtitle,
        icon = Icons.Filled.OfflinePin,
        emptyMessageRes = Res.string.collection_offline_empty
    ),
    ARCHIVED(
        titleRes = Res.string.collection_archived_title,
        subtitleRes = Res.string.collection_archived_subtitle,
        icon = Icons.Filled.Archive,
        emptyMessageRes = Res.string.collection_archived_empty
    ),
    HIDDEN(
        titleRes = Res.string.collection_hidden_title,
        subtitleRes = Res.string.collection_hidden_subtitle,
        icon = Icons.Filled.VisibilityOff,
        emptyMessageRes = Res.string.collection_hidden_empty
    ),
    DOCUMENTS(
        titleRes = null,
        subtitleRes = null,
        icon = Icons.Filled.Description,
        emptyMessageRes = null,
        plainTitle = "Documents",
        plainSubtitle = "All indexed documents",
        plainEmptyMessage = "Indexed PDF, text and office files appear here."
    ),
    APKS(
        titleRes = null,
        subtitleRes = null,
        icon = Icons.Filled.Android,
        emptyMessageRes = null,
        plainTitle = "APKs",
        plainSubtitle = "All installed and saved APK files",
        plainEmptyMessage = "APK files on this device appear here."
    ),
    PHOTOS(
        titleRes = null,
        subtitleRes = null,
        icon = Icons.Filled.Photo,
        emptyMessageRes = null,
        plainTitle = "Photos",
        plainSubtitle = "All indexed photos",
        plainEmptyMessage = "Photos on this device appear here."
    ),
    VIDEOS(
        titleRes = null,
        subtitleRes = null,
        icon = Icons.Filled.VideoLibrary,
        emptyMessageRes = null,
        plainTitle = "Videos",
        plainSubtitle = "All indexed videos",
        plainEmptyMessage = "Videos on this device appear here."
    )
}

/** Classic collections whose rows can be removed from the collection with one tap. */
val CollectionType.canRemoveFrom: Boolean
    get() = this == CollectionType.FAVORITES || this == CollectionType.AVAILABLE_OFFLINE ||
            this == CollectionType.ARCHIVED || this == CollectionType.HIDDEN
