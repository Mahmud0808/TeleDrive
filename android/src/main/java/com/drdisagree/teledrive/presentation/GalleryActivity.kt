package com.drdisagree.teledrive.presentation

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.format.DateUtils
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Media(
    val uri: Uri, val video: Boolean, val time: Long, val duration: Long, val album: String
)

private val Card = Color(0xFF242424)
private val Full: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

class GalleryActivity : ComponentActivity() {
    private var refresh by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        refresh++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Gallery(refresh) { refresh++ } }
    }
}

private fun load(context: Context): List<Media> {
    val files = MediaStore.Files.getContentUri("external")
    val columns = arrayOf(
        "_id", "media_type", "date_modified", "duration", "bucket_display_name"
    )
    val list = mutableListOf<Media>()
    // duration and bucket_display_name exist on every file row from Android 10
    context.contentResolver.query(
        files, columns, "media_type IN (1,3)", null, "date_modified DESC"
    )?.use { c ->
        while (c.moveToNext()) {
            val video = c.getInt(1) == 3
            val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            list += Media(
                ContentUris.withAppendedId(base, c.getLong(0)), video,
                c.getLong(2) * 1000, c.getLong(3), c.getString(4) ?: "Other"
            )
        }
    }
    return list
}

@Composable
private fun Gallery(refresh: Int, reload: () -> Unit) {
    val context = LocalContext.current
    var media by remember { mutableStateOf(emptyList<Media>()) }
    var albumsTab by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { reload() }
    LaunchedEffect(Unit) {
        permission.launch(
            if (Build.VERSION.SDK_INT >= 33) arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO
            ) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        )
    }
    LaunchedEffect(refresh) {
        media = withContext(Dispatchers.IO) {
            runCatching { load(context) }.getOrDefault(emptyList())
        }
    }
    BackHandler(open != null) { open = null }

    val albums = remember(media) { media.groupBy { it.album } }
    Box(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
        val album = open
        when {
            album != null -> Photos(
                when (album) {
                    "All photos" -> media
                    "Videos" -> media.filter { it.video }
                    else -> albums[album].orEmpty()
                }, album
            )
            albumsTab -> Albums(media, albums) { open = it }
            else -> Photos(media, null)
        }
        if (album == null) Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
                .clip(RoundedCornerShape(32.dp)).background(Card.copy(alpha = .95f))
        ) {
            listOf("Photos" to false, "Albums" to true).forEach { (name, tab) ->
                Text(
                    name,
                    color = if (albumsTab == tab) Color.White else Color.Gray,
                    fontSize = 16.sp,
                    modifier = Modifier.clickable { albumsTab = tab }
                        .padding(horizontal = 32.dp, vertical = 18.dp)
                )
            }
        }
    }
}

@Composable
private fun Photos(media: List<Media>, title: String?) {
    val context = LocalContext.current
    val days = remember(media) {
        media.groupBy {
            when {
                DateUtils.isToday(it.time) -> "Today"
                DateUtils.isToday(it.time + DateUtils.DAY_IN_MILLIS) -> "Yesterday"
                else -> DateUtils.formatDateTime(context, it.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR)
            }
        }
    }
    LazyVerticalGrid(
        GridCells.Fixed(5),
        contentPadding = PaddingValues(bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        item(span = Full) {
            if (title != null) Heading(title) else Column {
                Text("Photos", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(start = 26.dp, top = 56.dp, bottom = 40.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val videos = media.count { it.video }
                    Text("${media.size - videos} photos and $videos videos", color = Color.White)
                    Text("Open TeleDrive ›", color = Color(0xFF1E88E5), modifier = Modifier
                        .clickable { context.startActivity(Intent(context, MainActivity::class.java)) }
                        .padding(8.dp))
                }
            }
        }
        days.forEach { (day, items) ->
            item(span = Full) {
                Text(day, color = Color.White, fontSize = 16.sp,
                    modifier = Modifier.padding(start = 26.dp, top = 24.dp, bottom = 16.dp))
            }
            items(items, key = { it.uri.toString() }) { Tile(it) }
        }
    }
}

@Composable
private fun Tile(item: Media, modifier: Modifier = Modifier, clickable: Boolean = true) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, item.uri) {
        value = withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT < 29) null else runCatching {
                context.contentResolver.loadThumbnail(item.uri, Size(256, 256), null).asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.aspectRatio(1f).background(Card).clickable(enabled = clickable) {
        context.startActivity(
            Intent(context, ViewerActivity::class.java)
                .setDataAndType(item.uri, if (item.video) "video/*" else "image/*")
        )
    }) {
        bitmap?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (item.video && clickable) Text(
            "▷ " + DateUtils.formatElapsedTime(item.duration / 1000),
            color = Color.White, fontSize = 11.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
        )
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 24.dp, top = 28.dp, bottom = 16.dp))
}

@Composable
private fun Albums(media: List<Media>, albums: Map<String, List<Media>>, open: (String) -> Unit) {
    val pinned = listOf(
        "All photos" to media,
        "Camera" to albums["Camera"].orEmpty(),
        "Screenshots" to albums["Screenshots"].orEmpty(),
        "Videos" to media.filter { it.video }
    )
    LazyVerticalGrid(
        GridCells.Fixed(6),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = Full) { Heading("Pinned") }
        items(pinned, span = { GridItemSpan(3) }) { (name, list) ->
            Row(
                Modifier.clip(RoundedCornerShape(14.dp)).background(Card)
                    .clickable { open(name) }.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val thumb = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                list.firstOrNull()?.let { Tile(it, thumb, false) } ?: Box(thumb)
                Column(Modifier.padding(start = 10.dp)) {
                    Text(name, color = Color.White, maxLines = 1)
                    Text("${list.size}", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
        item(span = Full) { Heading("Albums") }
        items(albums.entries.toList(), span = { GridItemSpan(2) }) { (name, list) ->
            Column(Modifier.clickable { open(name) }) {
                Tile(list.first(), Modifier.clip(RoundedCornerShape(18.dp)), false)
                Text(name, color = Color.White, modifier = Modifier.padding(start = 8.dp, top = 6.dp))
                Text("${list.size}", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
