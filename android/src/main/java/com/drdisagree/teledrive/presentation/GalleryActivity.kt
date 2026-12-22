package com.drdisagree.teledrive.presentation

import android.Manifest
import android.content.ClipData
import android.provider.DocumentsContract
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import android.util.LruCache
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.drdisagree.teledrive.core.telegram.TelegramAuthState
import com.drdisagree.teledrive.domain.repository.SyncRepository
import kotlinx.coroutines.flow.collectLatest
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject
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
    val uri: Uri, val video: Boolean, val time: Long, val duration: Long, val album: String,
    val name: String = "", val size: Long = 0, val cloud: DriveFile? = null, val backedUp: Boolean = false,
    val w: Int = 0, val h: Int = 0, val path: String = ""
)

private var appTheme by mutableStateOf("Dark")
private val fg get() = if (appTheme == "Light") Color(0xFF111111) else Color.White
private val Card get() = when (appTheme) {
    "Light" -> Color(0xFFEDEDED)
    "Glass" -> Color.White.copy(alpha = .16f)
    else -> Color(0xFF242424)
}
private val Background get() = Brush.verticalGradient(
    when (appTheme) {
        "Light" -> listOf(Color.White, Color.White)
        "Glass" -> listOf(Color(0xFF0E1630), Color(0xFF231236), Color(0xFF062624))
        else -> listOf(Color.Black, Color.Black)
    }
)
private val Full: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

class GalleryActivity : ComponentActivity() {
    private val files: FileRepository by inject()
    private val transfers: TransferRepository by inject()
    private val telegram: TelegramClient by inject()
    private val sync: SyncRepository by inject()

    private var refresh by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        refresh++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appTheme = getPreferences(MODE_PRIVATE).getString("appTheme", "Dark")!!.let { if (it == "Light") it else "Dark" }
        enableEdgeToEdge()
        columns = getPreferences(MODE_PRIVATE).getInt("columns", 5)
        val firstOpen = savedInstanceState == null
        cleanShared(this)
        pickerMode = intent.action == Intent.ACTION_GET_CONTENT || intent.action == Intent.ACTION_PICK
        pickerMultiple = pickerMode && intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
        picks.clear()
        onPick = { chosen -> deliver(chosen) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                telegram.authState.collectLatest { state ->
                    signedIn = state == TelegramAuthState.Ready
                    if (signedIn) {
                        onResync = { lifecycleScope.launch { runSync() } }
                        runSync()
                        sync.followRemoteChanges()
                    }
                }
            }
        }
        setContent {
            val cloud by remember {
                files.observeFiles(FileQuerySpec(categories = listOf(FileCategory.IMAGE, FileCategory.VIDEO)))
                    .conflate().transform { emit(it); delay(1500) }
            }.collectAsState(emptyList())
            LaunchedEffect(appTheme) {
                getPreferences(MODE_PRIVATE).edit().putString("appTheme", appTheme).apply()
                WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = appTheme == "Light"
            }
            CompositionLocalProvider(
                LocalCloudThumb provides { f ->
                    val chat = f.chatId; val message = f.messageId
                    if (chat == null || message == null) null else telegram.fetchThumbnail(chat, message)
                },
                LocalCloudOpen provides { f, send -> openCloud(f, send) }
            ) {
                Gallery(refresh, cloud) { refresh++ }
                if (firstOpen && !pickerMode) Welcome()
            }
            LaunchedEffect(columns) {
                getPreferences(MODE_PRIVATE).edit().putInt("columns", columns).apply()
            }
        }
    }
    /** Hands the chosen items back to the app that asked for them. */
    private fun deliver(chosen: List<Pick>) {
        val uris = chosen.map { pick ->
            pick.cloud?.let { DocumentsContract.buildDocumentUri("$packageName.cloudocs", "f:${it.id}") } ?: pick.uri
        }
        if (uris.isEmpty()) return
        val result = Intent().addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        result.data = uris[0]
        result.clipData = ClipData.newRawUri("Gallery", uris[0]).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
        setResult(RESULT_OK, result)
        picks.clear()
        finish()
    }

    private suspend fun runSync() {
        cloudStatus = "syncing…"
        cloudStatus = runCatching { sync.syncOnStart() }
            .fold({ "" }, { "sync error: ${it.message ?: it::class.simpleName}" })
    }

    private fun openCloud(file: DriveFile, send: Boolean) {
        lifecycleScope.launch {
            Toast.makeText(this@GalleryActivity, "Downloading…", Toast.LENGTH_SHORT).show()
            var path = file.localPath?.takeIf { File(it).isFile }
            if (path == null) {
                transfers.enqueueDownload(file.id)
                path = withTimeoutOrNull(300_000) {
                    files.observeFile(file.id)
                        .mapNotNull { f -> f?.localPath?.takeIf { File(it).isFile } }.first()
                }
            }
            if (path == null) {
                Toast.makeText(this@GalleryActivity, "Download didn't finish", Toast.LENGTH_LONG).show()
                return@launch
            }
            runCatching {
                val uri = FileProvider.getUriForFile(
                    this@GalleryActivity, "$packageName.fileprovider", File(path!!)
                )
                val video = file.category == FileCategory.VIDEO
                if (send) share(this@GalleryActivity, uri, video) else startActivity(
                    Intent(this@GalleryActivity, ViewerActivity::class.java)
                        .setDataAndType(uri, if (video) "video/*" else "image/*")
                )
            }.onFailure {
                Toast.makeText(this@GalleryActivity, "Couldn't open this file", Toast.LENGTH_LONG).show()
            }
        }
    }
}

private val LocalCloudThumb = staticCompositionLocalOf<suspend (DriveFile) -> ByteArray?> { { null } }
private val LocalCloudOpen = staticCompositionLocalOf<(DriveFile, Boolean) -> Unit> { { _, _ -> } }
private var columns by mutableIntStateOf(5)
private var cloudStatus by mutableStateOf("")
private var cloudCount by mutableIntStateOf(0)
private var onResync: () -> Unit = {}
private var signedIn by mutableStateOf(false)
private val decoding = Semaphore(4)
private val thumbs = object : LruCache<Uri, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
    override fun sizeOf(key: Uri, value: ImageBitmap) = value.width * value.height * 4
}

private fun load(context: Context): List<Media> {
    val files = MediaStore.Files.getContentUri("external")
    val columns = arrayOf(
        "_id", "media_type", "date_modified", "duration", "bucket_display_name", "_display_name", "_size", "width", "height", "_data"
    )
    val list = mutableListOf<Media>()
    // duration and bucket_display_name exist on every file row from Android 10
    context.contentResolver.query(
        files, columns, "media_type IN (1,3) AND _data NOT LIKE '%/.%'" +
            if (Build.VERSION.SDK_INT >= 30) " AND is_trashed = 0 AND is_pending = 0" else "", null, "date_modified DESC"
    )?.use { c ->
        while (c.moveToNext()) {
            val video = c.getInt(1) == 3
            val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            list += Media(
                ContentUris.withAppendedId(base, c.getLong(0)), video,
                c.getLong(2) * 1000, c.getLong(3), c.getString(4) ?: "Other",
                c.getString(5).orEmpty(), c.getLong(6),
                w = c.getInt(7), h = c.getInt(8), path = c.getString(9).orEmpty()
            )
        }
    }
    return list
}

@Composable
private fun Gallery(refresh: Int, cloud: List<DriveFile>, reload: () -> Unit) {
    val context = LocalContext.current
    var local by remember { mutableStateOf(emptyList<Media>()) }
    SideEffect { cloudCount = cloud.size }
    val media by produceState(emptyList<Media>(), local, cloud) {
        value = withContext(Dispatchers.Default) {
        // Same byte size means the same photo or video, even if it was renamed on upload
        val stored = cloud.filter { it.messageId != null && !it.isHidden && it.trashedAt == null }
        val localSizes = local.map { it.size }.toHashSet()
        val localPaths = local.map { it.path }.filter { it.isNotEmpty() }.toHashSet()
        val localShapes = local.filter { it.w > 0 }.groupBy({ it.w to it.h }, { it.time })
        val cloudSizes = stored.map { it.sizeBytes }.toHashSet()
        val cloudPaths = stored.mapNotNull { it.localPath }.toHashSet()
        val cloudShapes = stored.filter { (it.width ?: 0) > 0 }
            .groupBy({ it.width!! to it.height!! }, { it.modifiedAt })
        fun onPhone(c: DriveFile) = c.sizeBytes in localSizes || c.localPath in localPaths ||
            localShapes[(c.width ?: 0) to (c.height ?: 0)]?.any { kotlin.math.abs(it - c.modifiedAt) < 3000 } == true
        fun backedUp(m: Media) = m.size in cloudSizes || m.path in cloudPaths ||
            cloudShapes[m.w to m.h]?.any { kotlin.math.abs(it - m.time) < 3000 } == true
        // The same file saved in two folders (same bytes and dimensions) shows once
        val distinctLocal = local.groupBy { Triple(it.size, it.w, it.h) }.flatMap { (key, copies) ->
            if (key.first > 0 && key.second > 0) copies.sortedBy { if (it.album == "Camera") 0 else 1 }.take(1)
            else copies
        }
        val phone = distinctLocal.map { it.copy(backedUp = backedUp(it)) }
        (phone + stored.filter {
            !onPhone(it)
        }.distinctBy { it.sizeBytes }.map {
            Media(
                Uri.parse("cloud:${it.id}"), it.category == FileCategory.VIDEO, it.modifiedAt,
                it.durationMs ?: 0, "Cloud", it.name, it.sizeBytes, it
            )
        }
        ).sortedByDescending { it.time }
        }
    }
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
        local = withContext(Dispatchers.IO) {
            runCatching { load(context) }.getOrDefault(emptyList())
        }
    }
    BackHandler(open != null) { open = null }

    val albums = remember(media) { media.groupBy { it.album } }
    Box(
        Modifier.fillMaxSize().background(Background).systemBarsPadding().pointerInput(Unit) {
            var total = 0f
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = {
                    if (open == null && picks.isEmpty()) {
                        if (total < -120f) albumsTab = true else if (total > 120f) albumsTab = false
                    }
                },
                onDragCancel = { total = 0f }
            ) { _, amount -> total += amount }
        }
    ) {
        val album = open
        if (album != null) Photos(
            when (album) {
                "All photos" -> media
                "Videos" -> media.filter { it.video }
                else -> albums[album].orEmpty()
            }, album
        ) else Crossfade(albumsTab, animationSpec = tween(220)) { tab ->
            if (tab) Albums(media, albums) { open = it } else Photos(media, null)
        }
        if (album == null && picks.isEmpty()) Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
                .clip(RoundedCornerShape(32.dp)).background(Card.compositeOver(if (appTheme == "Light") Color.White else Color(0xFF1A1A2E)))
        ) {
            listOf("Photos" to false, "Albums" to true).forEach { (name, tab) ->
                Text(
                    name,
                    color = if (albumsTab == tab) fg else Color.Gray,
                    fontSize = 16.sp,
                    modifier = Modifier.clip(RoundedCornerShape(32.dp)).clickable { albumsTab = tab }
                        .padding(horizontal = 32.dp, vertical = 18.dp)
                )
            }
        }
        ShareBar(Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Photos(media: List<Media>, title: String?) {
    SideEffect { viewerQueue = media.map { Pick(it.uri, it.video, it.cloud, it.backedUp) } }
    val context = LocalContext.current
    val days by produceState(emptyMap<String, List<Media>>(), media) {
        value = withContext(Dispatchers.Default) { media.groupBy {
            when {
                DateUtils.isToday(it.time) -> "Today"
                DateUtils.isToday(it.time + DateUtils.DAY_IN_MILLIS) -> "Yesterday"
                else -> DateUtils.formatDateTime(context, it.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR)
            }
        } }
    }
    LazyVerticalGrid(
        GridCells.Fixed(columns),
        modifier = Modifier.pinchColumns(),
        contentPadding = PaddingValues(bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        item(span = Full) {
            if (title != null) Heading(title) else Column {
                Text("Photos", color = fg, fontSize = 34.sp, fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(start = 26.dp, top = 56.dp, bottom = 40.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val videos = media.count { it.video }
                    Text("${media.size - videos} photos and $videos videos", color = fg)
                    if (signedIn) Text(
                        "Cloud: $cloudCount files" + if (cloudStatus.isNotEmpty()) " · $cloudStatus" else " · tap to sync",
                        color = fg.copy(alpha = 0.6f), fontSize = 13.sp,
                        modifier = Modifier.clickable { onResync() }.padding(8.dp)
                    )
                    Row {
                        if (!signedIn) Text("Sign in to cloud ›", color = Color(0xFF1E88E5), modifier = Modifier
                            .clickable { context.startActivity(Intent(context, MainActivity::class.java)) }
                            .padding(8.dp))
                        Text("Theme: $appTheme", color = fg, modifier = Modifier.clickable {
                            appTheme = when (appTheme) { "Dark" -> "Light"; else -> "Dark" }
                        }.padding(8.dp))
                    }
                    CleanButton()
                }
            }
        }
        days.forEach { (day, items) ->
            item(span = Full) {
                Text(day, color = fg, fontSize = 16.sp,
                    modifier = Modifier.padding(start = 26.dp, top = 24.dp, bottom = 16.dp))
            }
            items(items, key = { it.uri.toString() }) { Tile(it, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun Tile(item: Media, modifier: Modifier = Modifier, clickable: Boolean = true) {
    val context = LocalContext.current
    val cloudThumb = LocalCloudThumb.current
    val cloudOpen = LocalCloudOpen.current
    val bitmap by produceState<ImageBitmap?>(thumbs.get(item.uri), item.uri) {
        if (value == null) value = withContext(Dispatchers.IO) { decoding.withPermit {
            runCatching {
                val file = item.cloud
                if (file != null) cloudThumb(file)?.let {
                    BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap()
                } else if (Build.VERSION.SDK_INT < 29) null else context.contentResolver.loadThumbnail(item.uri, Size(200, 200), null).asImageBitmap()
            }.getOrNull()?.also { thumbs.put(item.uri, it) }
        } }
    }
    Box(modifier.aspectRatio(1f).background(Card).then(if (!clickable) Modifier else Modifier.combinedClickable(onLongClick = { togglePick(Pick(item.uri, item.video, item.cloud)) }) {
        if (pickerMode && !pickerMultiple && picks.isEmpty()) onPick(listOf(Pick(item.uri, item.video, item.cloud)))
        else if (pickerMode || picks.isNotEmpty()) togglePick(Pick(item.uri, item.video, item.cloud))
        else if (item.cloud != null) context.startActivity(
            Intent(context, ViewerActivity::class.java)
                .putExtra("cloudId", item.cloud.id)
                .setType(if (item.video) "video/*" else "image/*")
        ) else context.startActivity(
            Intent(context, ViewerActivity::class.java)
                .setDataAndType(item.uri, if (item.video) "video/*" else "image/*")
        )
    })) {
        bitmap?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (clickable && item.uri in picks) Box(
            Modifier.fillMaxSize().background(Color(0x801E88E5)), contentAlignment = Alignment.Center
        ) { Text("✓", color = Color.White, fontSize = 28.sp) }
        if (item.cloud != null || item.backedUp) Text("☁", color = Color.White, fontSize = 14.sp,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp))
        if (item.video && clickable) Text(
            "▷ " + DateUtils.formatElapsedTime(item.duration / 1000),
            color = Color.White, fontSize = 11.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
        )
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, color = fg, fontSize = 20.sp, fontWeight = FontWeight.Medium,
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
                    Text(name, color = fg, maxLines = 1)
                    Text("${list.size}", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
        item(span = Full) { Heading("Albums") }
        items(albums.entries.toList(), span = { GridItemSpan(2) }) { (name, list) ->
            Column(Modifier.clickable { open(name) }) {
                Tile(list.first(), Modifier.clip(RoundedCornerShape(18.dp)), false)
                Text(name, color = fg, modifier = Modifier.padding(start = 8.dp, top = 6.dp))
                Text("${list.size}", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        item(span = Full) {
            Text("© 2026 Gallery by Azma Refanda", color = Color.Gray, fontSize = 12.sp,
                modifier = Modifier.padding(12.dp))
        }
    }
}

private fun Modifier.pinchColumns() = pointerInput(Unit) {
    awaitEachGesture {
        var zoom = 1f
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.size > 1) {
                zoom *= event.calculateZoom()
                event.changes.forEach { it.consume() }
                if (zoom > 1.25f) { columns = (columns - 1).coerceAtLeast(3); zoom = 1f }
                if (zoom < 0.8f) { columns = (columns + 1).coerceAtMost(7); zoom = 1f }
            }
        } while (event.changes.any { it.pressed })
    }
}
