package com.drdisagree.teledrive.presentation

import android.Manifest
import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.text.format.DateUtils
import android.util.LruCache
import android.util.Size
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.drdisagree.teledrive.core.telegram.TelegramAuthState
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject

private data class Media(
    val uri: Uri, val video: Boolean, val time: Long, val duration: Long, val album: String,
    val name: String = "", val size: Long = 0, val cloud: DriveFile? = null, val backedUp: Boolean = false,
    val w: Int = 0, val h: Int = 0, val path: String = "", val dateAdded: Long = time,
    val albumSubtitle: String? = null
)

private val MiuiBlue = Color(0xFF0D84FF)
private var appTheme by mutableStateOf("Dark")
private val fg get() = if (appTheme == "Light") Color(0xFF111111) else Color.White
private val Card get() = when (appTheme) {
    "Light" -> Color(0xFFEDEDED)
    "Glass" -> Color.White.copy(alpha = .16f)
    else -> Color(0xFF1F1F1F)
}
private val Background get() = Brush.verticalGradient(
    when (appTheme) {
        "Light" -> listOf(Color.White, Color.White)
        "Glass" -> listOf(Color(0xFF0E1630), Color(0xFF231236), Color(0xFF062624))
        else -> listOf(Color.Black, Color.Black)
    }
)
private val Full: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

// State MIUI Gallery Features
private var sortByCapture by mutableStateOf(true)
private var mediaFilter by mutableStateOf("All") // All, Photos, Videos
private var showCustomSheet by mutableStateOf(false)
private var showSettingsScreen by mutableStateOf(false)
private var showRecentlyDeleted by mutableStateOf(false)
private var activeCreativity by mutableStateOf<String?>(null) // "Collage", "Video editor", "Clip" 
private var showSearchDialog by mutableStateOf(false)
private var searchQuery by mutableStateOf("")
private var showPinned by mutableStateOf(true)
private var showAlbumsSection by mutableStateOf(true)
private var showMemories by mutableStateOf(true)
private var showCreativity by mutableStateOf(true)
private var showMore by mutableStateOf(true)
private var pickerMimeFilter by mutableStateOf<String?>(null)
private var showAllAlbumsScreen by mutableStateOf(false)
private var albumsPreviewCount by mutableIntStateOf(3) // 0 = tampilkan semua
private var albumsSortMode by mutableStateOf("Date modified")
private var customCreatedAlbums by mutableStateOf<List<String>>(emptyList())
private var customAlbumOrder by mutableStateOf<List<String>>(emptyList())
private var showMoreAlbumsScreen by mutableStateOf(false)
private var moreAlbumsAdded by mutableStateOf<Set<String>>(emptySet())
private var moreAlbumsExcluded by mutableStateOf<Set<String>>(emptySet())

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
        val prefs = getPreferences(MODE_PRIVATE)
        appTheme = prefs.getString("appTheme", "Dark")!!.let { if (it == "Light") it else "Dark" }
        columns = prefs.getInt("columns", 4)
        showPinned = prefs.getBoolean("showPinned", true)
        showAlbumsSection = prefs.getBoolean("showAlbumsSection", true)
        showMemories = prefs.getBoolean("showMemories", true)
        showCreativity = prefs.getBoolean("showCreativity", true)
        showMore = prefs.getBoolean("showMore", true)
        albumsPreviewCount = prefs.getInt("albumsPreviewCount", 3)
        albumsSortMode = prefs.getString("albumsSortMode", "Date modified") ?: "Date modified"
        customCreatedAlbums = prefs.getString("customCreatedAlbums", "")
            .orEmpty().split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        customAlbumOrder = prefs.getString("customAlbumOrder", "")
            .orEmpty().split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        moreAlbumsAdded = prefs.getString("moreAlbumsAdded", "")
            .orEmpty().split("\n").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        moreAlbumsExcluded = prefs.getString("moreAlbumsExcluded", "")
            .orEmpty().split("\n").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

        enableEdgeToEdge()
        val firstOpen = savedInstanceState == null
        cleanShared(this)
        pickerMode = intent.action == Intent.ACTION_GET_CONTENT ||
            intent.action == Intent.ACTION_PICK ||
            intent.action == "android.provider.action.PICK_IMAGES"
        pickerMultiple = pickerMode && (
            intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false) ||
                intent.getIntExtra("android.provider.extra.PICK_IMAGES_MAX", 1) > 1
            )
        pickerMimeFilter = intent.type?.takeIf { pickerMode }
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
                prefs.edit().putString("appTheme", appTheme).apply()
                WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = appTheme == "Light"
            }
            CompositionLocalProvider(
                LocalCloudThumb provides { f ->
                    val chat = f.chatId; val message = f.messageId
                    if (chat == null || message == null) null else telegram.fetchThumbnail(chat, message)
                },
                LocalCloudOpen provides { f, send -> openCloud(f, send) },
                LocalCloudFolderPath provides { folderId ->
                    val segments = mutableListOf<String>()
                    val visited = HashSet<String>()
                    var curId: String? = folderId
                    while (curId != null && visited.add(curId)) {
                        val folder = runCatching { files.getFolder(curId) }.getOrNull() ?: break
                        val fName = folder.name.trim()
                        if (fName.isNotEmpty()) segments.add(0, fName)
                        curId = folder.parentId
                    }
                    segments
                }
            ) {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    Gallery(refresh, cloud) { refresh++ }

                    AnimatedVisibility(
                        visible = showSettingsScreen,
                        enter = slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it } +
                            fadeIn(tween(320, easing = FastOutSlowInEasing)),
                        exit = slideOutHorizontally(tween(350, easing = FastOutSlowInEasing)) { it } +
                            fadeOut(tween(280, easing = FastOutSlowInEasing))
                    ) {
                        BackHandler { showSettingsScreen = false }
                        MiuiSettingsScreen(
                            onBack = { showSettingsScreen = false },
                            onOpenTeleDrive = { startActivity(Intent(this@GalleryActivity, MainActivity::class.java)) }
                        )
                    }

                    AnimatedVisibility(
                        visible = showRecentlyDeleted,
                        enter = slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it } +
                            fadeIn(tween(320, easing = FastOutSlowInEasing)),
                        exit = slideOutHorizontally(tween(350, easing = FastOutSlowInEasing)) { it } +
                            fadeOut(tween(280, easing = FastOutSlowInEasing))
                    ) {
                        BackHandler { showRecentlyDeleted = false }
                        MiuiRecentlyDeletedScreen(
                            onBack = { showRecentlyDeleted = false }
                        )
                    }

                    AnimatedVisibility(
                        visible = activeCreativity != null,
                        enter = slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it } +
                            fadeIn(tween(320, easing = FastOutSlowInEasing)),
                        exit = slideOutHorizontally(tween(350, easing = FastOutSlowInEasing)) { it } +
                            fadeOut(tween(280, easing = FastOutSlowInEasing))
                    ) {
                        val mode = activeCreativity ?: "Collage"
                        BackHandler { activeCreativity = null }
                        MiuiCreativityScreen(
                            mode = mode,
                            cloudFiles = cloud,
                            onBack = { activeCreativity = null }
                        )
                    }
                }
                if (firstOpen && !pickerMode) Welcome()
            }
            LaunchedEffect(columns) {
                prefs.edit().putInt("columns", columns).apply()
            }
            LaunchedEffect(albumsPreviewCount) {
                prefs.edit().putInt("albumsPreviewCount", albumsPreviewCount).apply()
            }
            LaunchedEffect(albumsSortMode) {
                prefs.edit().putString("albumsSortMode", albumsSortMode).apply()
            }
            LaunchedEffect(customCreatedAlbums) {
                prefs.edit().putString("customCreatedAlbums", customCreatedAlbums.joinToString("\n")).apply()
            }
            LaunchedEffect(customAlbumOrder) {
                prefs.edit().putString("customAlbumOrder", customAlbumOrder.joinToString("\n")).apply()
            }
            LaunchedEffect(moreAlbumsAdded) {
                prefs.edit().putString("moreAlbumsAdded", moreAlbumsAdded.joinToString("\n")).apply()
            }
            LaunchedEffect(moreAlbumsExcluded) {
                prefs.edit().putString("moreAlbumsExcluded", moreAlbumsExcluded.joinToString("\n")).apply()
            }
        }
    }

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
private val LocalCloudFolderPath = staticCompositionLocalOf<suspend (String) -> List<String>> { { emptyList() } }
private var columns by mutableIntStateOf(4)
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
        "_id", "media_type", "date_modified", "duration", "bucket_display_name",
        "_display_name", "_size", "width", "height", "_data", "date_added"
    )
    val list = mutableListOf<Media>()
    context.contentResolver.query(
        files, columns, "media_type IN (1,3) AND _data NOT LIKE '%/.%'" +
            if (Build.VERSION.SDK_INT >= 30) " AND is_trashed = 0 AND is_pending = 0" else "", null, "date_modified DESC"
    )?.use { c ->
        while (c.moveToNext()) {
            val video = c.getInt(1) == 3
            val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val modTime = c.getLong(2) * 1000L
            val addedTime = (c.getLong(10) * 1000L).takeIf { it > 0L } ?: modTime
            list += Media(
                ContentUris.withAppendedId(base, c.getLong(0)), video,
                modTime, c.getLong(3), c.getString(4) ?: "Other",
                c.getString(5).orEmpty(), c.getLong(6),
                w = c.getInt(7), h = c.getInt(8), path = c.getString(9).orEmpty(),
                dateAdded = addedTime
            )
        }
    }
    return list
}

private fun isAutoSpamAlbum(key: String, list: List<Media>): Boolean {
    val leaf = albumDisplayTitle(key).trim().lowercase()
    val parent = albumDisplaySubtitle(key, list)?.trim()?.lowercase().orEmpty()
    val exactSpam = setOf(
        "res", "assets", "src", "main", "drawable", "mipmap",
        "composerresources", "composeResources".lowercase(),
        "screens", "readme", "values", "layout", "xml", "raw",
        "color", "anim", "font", "menu", "navigation"
    )
    if (leaf in exactSpam) return true
    if (leaf.startsWith("mipmap-") || leaf.startsWith("drawable-") ||
        leaf.startsWith("values-") || leaf.startsWith("layout-") ||
        leaf.startsWith("res-")) return true
    if (parent in setOf("res", "assets", "src", "composerresources", "main")) return true
    return false
}

private fun isInMoreAlbums(key: String, list: List<Media>): Boolean {
    if (key in moreAlbumsExcluded) return false
    if (key in moreAlbumsAdded) return true
    return isAutoSpamAlbum(key, list)
}

private fun albumDisplayTitle(key: String): String = key.substringBefore("\u0000")
private fun albumDisplaySubtitle(key: String, list: List<Media>): String? =
    key.substringAfter("\u0000", "").takeIf { it.isNotEmpty() }
        ?: list.firstNotNullOfOrNull { it.albumSubtitle }

private fun sortAlbumsList(
    albums: List<Pair<String, List<Media>>>,
    sortMode: String,
    customOrder: List<String>
): List<Pair<String, List<Media>>> = when (sortMode) {
    "Date created" -> albums.sortedByDescending { album ->
        val minDate: Long = album.second.map { it.dateAdded }.minOrNull() ?: 0L
        minDate
    }
    "Date modified" -> albums.sortedByDescending { album ->
        val maxDate: Long = album.second.map { it.time }.maxOrNull() ?: 0L
        maxDate
    }
    "Name" -> albums.sortedBy { "${albumDisplayTitle(it.first)} ${albumDisplaySubtitle(it.first, it.second).orEmpty()}".lowercase() }
    else -> {
        val indexMap = customOrder.withIndex().associate { it.value to it.index }
        albums.sortedBy { indexMap[it.first] ?: Int.MAX_VALUE }
    }
}

@Composable
private fun MiuiRoundedMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    MaterialTheme(
        shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(22.dp))
    ) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF202020), RoundedCornerShape(22.dp))
                .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Gallery(refresh: Int, cloud: List<DriveFile>, reload: () -> Unit) {
    val context = LocalContext.current
    val resolveFolderPath = LocalCloudFolderPath.current
    var local by remember { mutableStateOf(emptyList<Media>()) }
    var cloudFolderPaths by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    LaunchedEffect(cloud) {
        val ids = cloud.mapNotNull { it.folderId }.distinct()
        if (ids.isEmpty()) {
            cloudFolderPaths = emptyMap()
            return@LaunchedEffect
        }
        val missing = ids.filter { it !in cloudFolderPaths }
        if (missing.isNotEmpty()) {
            val resolved = withContext(Dispatchers.IO) {
                missing.associateWith { id ->
                    runCatching { resolveFolderPath(id) }.getOrDefault(emptyList())
                }
            }
            cloudFolderPaths = cloudFolderPaths + resolved
        }
    }
    SideEffect { cloudCount = cloud.size }
    val media by produceState(emptyList<Media>(), local, cloud, cloudFolderPaths, mediaFilter, sortByCapture, pickerMimeFilter, searchQuery) {
        value = withContext(Dispatchers.Default) {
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
            val distinctLocal = local.groupBy { Triple(it.size, it.w, it.h) }.flatMap { (key, copies) ->
                if (key.first > 0 && key.second > 0) copies.sortedBy { if (it.album == "Camera") 0 else 1 }.take(1)
                else copies
            }
            val phone = distinctLocal.map { it.copy(backedUp = backedUp(it)) }
            val uuidRegex = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
            val cloudOnly = stored.filter { !onPhone(it) }.distinctBy { it.id }

            // Canonical album name map from local phone albums so e.g. "camera" merges into "Camera"
            val canonicalAlbumNames = HashMap<String, String>()
            phone.forEach { m ->
                val key = m.album.trim().lowercase()
                if (key.isNotEmpty() && key !in canonicalAlbumNames) {
                    canonicalAlbumNames[key] = m.album.trim()
                }
            }

            // Build normalized path segments for each cloud item
            val cloudSegmentsById = HashMap<String, List<String>>(cloudOnly.size)
            val fullPathsByLeafLower = HashMap<String, MutableSet<String>>()
            cloudOnly.forEach { f ->
                val fromFolder = f.folderId?.let { cloudFolderPaths[it] }.orEmpty()
                val segs = if (fromFolder.isNotEmpty()) {
                    fromFolder.flatMap { it.replace('\\', '/').split('/') }
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !uuidRegex.matches(it) }
                } else {
                    val rawPath = f.localPath.orEmpty().trim().replace('\\', '/').trim('/')
                    val lastSeg = rawPath.substringAfterLast('/').trim()
                    val isFileName = lastSeg.contains('.') && lastSeg.equals(f.name, ignoreCase = true)
                    val dirPath = if (isFileName) rawPath.substringBeforeLast('/', "").trim('/') else rawPath
                    dirPath.split('/').map { it.trim() }.filter { it.isNotEmpty() && !uuidRegex.matches(it) }
                }
                if (segs.isNotEmpty()) {
                    cloudSegmentsById[f.id] = segs
                    val leafLower = segs.last().lowercase()
                    val fullLower = segs.joinToString("/").lowercase()
                    fullPathsByLeafLower.getOrPut(leafLower) { HashSet() }.add(fullLower)
                }
            }

            val cloudMedia = cloudOnly.map { f ->
                val segs = cloudSegmentsById[f.id].orEmpty()
                val pair: Pair<String, String?> = if (segs.isNotEmpty()) {
                    val leaf = segs.last()
                    val leafLower = leaf.lowercase()
                    val distinctPathsForLeaf = fullPathsByLeafLower[leafLower]?.size ?: 1
                    val parent = if (segs.size >= 2) segs[segs.size - 2] else null
                    val mergedLeaf = canonicalAlbumNames[leafLower] ?: leaf
                    if (distinctPathsForLeaf > 1 && parent != null) {
                        // Separate by full path with simple 2-line parent subtitle
                        "$mergedLeaf\u0000$parent" to parent
                    } else {
                        mergedLeaf to null
                    }
                } else {
                    // Opsi A fallback when no path / folderId exists
                    val fallback = when {
                        f.name.startsWith("Screenshot_", ignoreCase = true) -> canonicalAlbumNames["screenshots"] ?: "Screenshots"
                        f.name.startsWith("IMG_", ignoreCase = true) ||
                            f.name.startsWith("VID_", ignoreCase = true) -> canonicalAlbumNames["camera"] ?: "Camera"
                        else -> "Cloud"
                    }
                    fallback to null
                }
                val created = if (f.createdAt > 0L) f.createdAt else f.modifiedAt
                val modified = if (f.modifiedAt > 0L) f.modifiedAt else created
                Media(
                    Uri.parse("cloud:${f.id}"), f.category == FileCategory.VIDEO, modified,
                    f.durationMs ?: 0, pair.first, f.name, f.sizeBytes, f,
                    dateAdded = created, albumSubtitle = pair.second
                )
            }
            (phone + cloudMedia).filter { item ->
                val mime = pickerMimeFilter
                val passMime = when {
                    mime == null || mime == "*/*" -> true
                    mime.startsWith("image/") || mime == "vnd.android.cursor.dir/image" -> !item.video
                    mime.startsWith("video/") || mime == "vnd.android.cursor.dir/video" -> item.video
                    else -> true
                }
                val passUserFilter = when (mediaFilter) {
                    "Photos" -> !item.video
                    "Videos" -> item.video
                    else -> true
                }
                val passSearch = searchQuery.isBlank() || item.name.contains(searchQuery, ignoreCase = true) || albumDisplayTitle(item.album).contains(searchQuery, ignoreCase = true) || item.albumSubtitle?.contains(searchQuery, ignoreCase = true) == true
                passMime && passUserFilter && passSearch
            }.let { list ->
                if (sortByCapture) list.sortedByDescending { it.time }
                else list.sortedByDescending { it.name }
            }
        }
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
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
    BackHandler(
        enabled = showCustomSheet || showSearchDialog || picks.isNotEmpty() ||
            open != null || showMoreAlbumsScreen || showAllAlbumsScreen || pagerState.currentPage != 0
    ) {
        when {
            showCustomSheet -> showCustomSheet = false
            showSearchDialog -> { showSearchDialog = false; searchQuery = "" }
            picks.isNotEmpty() -> picks.clear()
            open != null -> open = null
            showMoreAlbumsScreen -> showMoreAlbumsScreen = false
            showAllAlbumsScreen -> showAllAlbumsScreen = false
            pagerState.currentPage != 0 -> scope.launch { pagerState.animateScrollToPage(0) }
        }
    }

    val albums = remember(media, customCreatedAlbums) {
        val grouped = media.groupBy { it.album }.toMutableMap()
        customCreatedAlbums.forEach { name ->
            if (name !in grouped) grouped[name] = emptyList()
        }
        grouped
    }
    val moreAlbumEntries = remember(albums, albumsSortMode, customAlbumOrder, moreAlbumsAdded, moreAlbumsExcluded) {
        sortAlbumsList(
            albums.entries.filter { isInMoreAlbums(it.key, it.value) }.map { it.key to it.value },
            albumsSortMode,
            customAlbumOrder
        )
    }
    val moreAlbumKeys = remember(moreAlbumEntries) { moreAlbumEntries.map { it.first }.toHashSet() }
    val sortedAlbumEntries = remember(albums, albumsSortMode, customAlbumOrder, moreAlbumKeys) {
        sortAlbumsList(
            albums.entries.filter { it.key !in moreAlbumKeys }.map { it.key to it.value },
            albumsSortMode,
            customAlbumOrder
        )
    }
    val visibleMedia = remember(media, moreAlbumKeys) {
        media.filter { it.album !in moreAlbumKeys }
    }
    Box(
        Modifier.fillMaxSize().background(Background).systemBarsPadding()
    ) {
        val album = open
        if (album != null) Photos(
            when (album) {
                "All photos" -> visibleMedia
                "Videos" -> visibleMedia.filter { it.video }
                else -> albums[album].orEmpty()
            },
            album,
            onBack = { open = null }
        ) else {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = picks.isEmpty() && !pickerMode && !showAllAlbumsScreen && !showMoreAlbumsScreen,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                if (page == 0) Photos(visibleMedia, null)
                else Albums(
                    media = visibleMedia,
                    albums = albums,
                    sortedAlbums = sortedAlbumEntries,
                    open = { open = it },
                    onOpenAllAlbums = { showAllAlbumsScreen = true }
                )
            }

            AnimatedVisibility(
                visible = showAllAlbumsScreen,
                enter = slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it } +
                    fadeIn(tween(280, easing = FastOutSlowInEasing)),
                exit = slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(240, easing = FastOutSlowInEasing))
            ) {
                MiuiAllAlbumsScreen(
                    albums = sortedAlbumEntries,
                    moreAlbumsCount = moreAlbumEntries.size,
                    sortMode = albumsSortMode,
                    onSortModeChange = { albumsSortMode = it },
                    onReorder = { newOrder -> customAlbumOrder = newOrder },
                    onBack = { showAllAlbumsScreen = false },
                    onOpenAlbum = { open = it },
                    onOpenMoreAlbums = { showMoreAlbumsScreen = true },
                    onMoveToMoreAlbums = { keys ->
                        moreAlbumsAdded = moreAlbumsAdded + keys
                        moreAlbumsExcluded = moreAlbumsExcluded - keys.toSet()
                        Toast.makeText(context, "${keys.size} album dipindah ke More albums", Toast.LENGTH_SHORT).show()
                    },
                    onCreateAlbum = { rawName ->
                        val cleaned = rawName.replace("\n", " ").trim()
                        if (cleaned.isNotEmpty()) {
                            val exists = albums.keys.any { it.equals(cleaned, ignoreCase = true) }
                            if (!exists) {
                                customCreatedAlbums = customCreatedAlbums + cleaned
                                if (cleaned !in customAlbumOrder) {
                                    customAlbumOrder = customAlbumOrder + cleaned
                                }
                                Toast.makeText(context, "Album \"$cleaned\" dibuat", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Album \"$cleaned\" sudah ada", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = showMoreAlbumsScreen,
                enter = slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it } +
                    fadeIn(tween(280, easing = FastOutSlowInEasing)),
                exit = slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(240, easing = FastOutSlowInEasing))
            ) {
                MiuiMoreAlbumsScreen(
                    albums = moreAlbumEntries,
                    onBack = { showMoreAlbumsScreen = false },
                    onOpenAlbum = { open = it },
                    onRestoreFromMoreAlbums = { keys ->
                        moreAlbumsExcluded = moreAlbumsExcluded + keys
                        moreAlbumsAdded = moreAlbumsAdded - keys.toSet()
                        Toast.makeText(context, "${keys.size} album dikeluarkan dari More albums", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // Bottom Floating Pill Tabs ala MIUI Gallery
        if (album == null && !showAllAlbumsScreen && picks.isEmpty()) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Card.compositeOver(if (appTheme == "Light") Color.White else Color(0xFF1A1A1A)))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Photos" to 0, "Albums" to 1).forEach { (name, page) ->
                    val selected = pagerState.currentPage == page
                    Row(
                        Modifier.clip(RoundedCornerShape(28.dp))
                            .background(if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { scope.launch { pagerState.animateScrollToPage(page) } }
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (page == 0) Icons.Rounded.Photo else Icons.Rounded.PhotoLibrary,
                            contentDescription = name,
                            tint = if (selected) fg else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            name,
                            color = if (selected) fg else Color.Gray,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Selection Mode Bottom Bar ala MIUI Gallery
        if (picks.isNotEmpty() && !pickerMode) {
            Surface(
                color = Color(0xFF161616),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiuiBottomAction(Icons.Rounded.Share, "Send") {
                        picks.values.firstOrNull()?.let { share(context, it.uri, it.video) }
                    }
                    MiuiBottomAction(Icons.Rounded.AutoAwesome, "Creativity") {
                        activeCreativity = "Collage"
                    }
                    MiuiBottomAction(Icons.Rounded.AddCircleOutline, "Add to album") {
                        Toast.makeText(context, "Tambah ke album segera hadir", Toast.LENGTH_SHORT).show()
                    }
                    MiuiBottomAction(Icons.Rounded.DeleteOutline, "Delete") {
                        Toast.makeText(context, "${picks.size} item dipilih untuk dihapus", Toast.LENGTH_SHORT).show()
                        picks.clear()
                    }
                }
            }
        } else {
            ShareBar(Modifier.align(Alignment.BottomCenter))
        }
    }

    if (showCustomSheet) {
        MiuiCustomAlbumsSheet(
            onDismiss = { showCustomSheet = false }
        )
    }
}

@Composable
private fun MiuiBottomAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
    }
}

@Composable
private fun Photos(media: List<Media>, title: String?, onBack: (() -> Unit)? = null) {
    SideEffect { viewerQueue = media.map { Pick(it.uri, it.video, it.cloud, it.backedUp) } }
    val context = LocalContext.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val days by produceState(emptyMap<String, List<Media>>(), media) {
        value = withContext(Dispatchers.Default) {
            media.groupBy {
                when {
                    DateUtils.isToday(it.time) -> "Today"
                    DateUtils.isToday(it.time + DateUtils.DAY_IN_MILLIS) -> "Yesterday"
                    else -> DateUtils.formatDateTime(context, it.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR)
                }
            }
        }
    }
    LazyVerticalGrid(
        GridCells.Fixed(columns),
        modifier = Modifier.pinchColumns(),
        contentPadding = PaddingValues(bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        item(span = Full) {
            if (picks.isNotEmpty() && !pickerMode) {
                // Header Selection Mode ala MIUI
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { picks.clear() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Batal", tint = fg)
                    }
                    Text(
                        "${picks.size} items selected",
                        color = fg,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                    IconButton(onClick = {
                        if (picks.size == media.size) picks.clear()
                        else media.forEach { if (it.uri !in picks) togglePick(Pick(it.uri, it.video, it.cloud)) }
                    }) {
                        Icon(Icons.Rounded.Checklist, contentDescription = "Pilih Semua", tint = MiuiBlue)
                    }
                }
            } else if (title != null) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = fg)
                        }
                    }
                    Text(
                        albumDisplayTitle(title),
                        color = fg,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    // Top action bar (Search, Sort/Filter, More 3-dots)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showSearchDialog = !showSearchDialog }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = fg)
                        }
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Sort & Filter", tint = fg)
                            }
                            MiuiRoundedMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Sort by capture date", color = if (sortByCapture) MiuiBlue else Color.White) },
                                    trailingIcon = { if (sortByCapture) Icon(Icons.Rounded.Check, null, tint = MiuiBlue) },
                                    onClick = { sortByCapture = true; showSortMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sort by date added", color = if (!sortByCapture) MiuiBlue else Color.White) },
                                    trailingIcon = { if (!sortByCapture) Icon(Icons.Rounded.Check, null, tint = MiuiBlue) },
                                    onClick = { sortByCapture = false; showSortMenu = false }
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                DropdownMenuItem(
                                    text = { Text("View mode (${columns} cols)", color = Color.White) },
                                    onClick = { columns = if (columns == 4) 3 else if (columns == 3) 5 else 4; showSortMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Filter: $mediaFilter", color = Color.White) },
                                    onClick = {
                                        mediaFilter = when (mediaFilter) {
                                            "All" -> "Photos"
                                            "Photos" -> "Videos"
                                            else -> "All"
                                        }
                                        showSortMenu = false
                                    }
                                )
                            }
                        }

                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = fg)
                            }
                            MiuiRoundedMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Free up space", color = Color.White) },
                                    onClick = {
                                        showMoreMenu = false
                                        onResync()
                                        Toast.makeText(context, "Menyinkronkan TeleDrive…", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Recently deleted items", color = Color.White) },
                                    onClick = {
                                        showMoreMenu = false
                                        showRecentlyDeleted = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Settings", color = Color.White) },
                                    onClick = {
                                        showMoreMenu = false
                                        showSettingsScreen = true
                                    }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showSearchDialog,
                        enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(250)),
                        exit = shrinkVertically(tween(250, easing = FastOutSlowInEasing)) + fadeOut(tween(200))
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search photos or albums…", color = Color.Gray) },
                            singleLine = true,
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.Gray)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        "Photos",
                        color = fg,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.padding(start = 24.dp, top = 4.dp, bottom = 20.dp)
                    )
                    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val videos = media.count { it.video }
                        Text("${media.size - videos} photos and $videos videos", color = fg, fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (signedIn) "TeleDrive Cloud: $cloudCount files" else "Keep your photos and videos safe ",
                                color = fg.copy(alpha = 0.6f),
                                fontSize = 13.sp
                            )
                            Text(
                                if (signedIn) (if (cloudStatus.isNotEmpty()) " · $cloudStatus" else " · Sync ›") else "Turn on ›",
                                color = MiuiBlue,
                                fontSize = 13.sp,
                                modifier = Modifier.clickable {
                                    if (signedIn) onResync()
                                    else context.startActivity(Intent(context, MainActivity::class.java))
                                }.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        days.forEach { (day, items) ->
            item(span = Full) {
                Text(
                    day,
                    color = fg,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 10.dp)
                )
            }
            items(items, key = { it.uri.toString() }) { Tile(it, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun Tile(item: Media, modifier: Modifier = Modifier, clickable: Boolean = true) {
    val context = LocalContext.current
    val cloudThumb = LocalCloudThumb.current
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
            Modifier.fillMaxSize().background(Color(0x400D84FF))
        ) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp)
                    .clip(CircleShape)
                    .background(MiuiBlue),
                contentAlignment = Alignment.Center
            ) {
                Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        } else if (clickable && (pickerMode && pickerMultiple || picks.isNotEmpty())) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    .background(Color.Black.copy(alpha = 0.25f))
            )
        }
        if (item.cloud != null || item.backedUp) Text("☁", color = Color.White, fontSize = 13.sp,
            modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp))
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
        modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 12.dp))
}

@Composable
private fun Albums(
    media: List<Media>,
    albums: Map<String, List<Media>>,
    sortedAlbums: List<Pair<String, List<Media>>>,
    open: (String) -> Unit,
    onOpenAllAlbums: () -> Unit
) {
    val context = LocalContext.current
    var showMoreMenu by remember { mutableStateOf(false) }
    val pinned = listOf(
        "All photos" to media,
        "Camera" to albums["Camera"].orEmpty(),
        "Screenshots" to albums["Screenshots"].orEmpty(),
        "Videos" to media.filter { it.video }
    )
    LazyVerticalGrid(
        GridCells.Fixed(6),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = Full) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showSearchDialog = !showSearchDialog }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = fg)
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = fg)
                        }
                        MiuiRoundedMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Free up space", color = Color.White) },
                                onClick = {
                                    showMoreMenu = false
                                    onResync()
                                    Toast.makeText(context, "Menyinkronkan TeleDrive…", Toast.LENGTH_SHORT).show()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Recently deleted items", color = Color.White) },
                                onClick = {
                                    showMoreMenu = false
                                    showRecentlyDeleted = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings", color = Color.White) },
                                onClick = {
                                    showMoreMenu = false
                                    showSettingsScreen = true
                                }
                            )
                        }
                    }
                }
                if (showSearchDialog) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search albums…", color = Color.Gray) },
                        singleLine = true,
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.Gray)
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                }
            }
        }
        if (showPinned) {
            item(span = Full) { Heading("Pinned") }
            items(pinned, span = { GridItemSpan(3) }) { (name, list) ->
                Row(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(Card)
                        .clickable { open(name) }.padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val thumb = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                    list.firstOrNull()?.let { Tile(it, thumb, false) } ?: Box(thumb.background(Color.White.copy(alpha = 0.05f)))
                    Column(Modifier.padding(start = 10.dp)) {
                        Text(name, color = fg, fontSize = 14.sp, maxLines = 1)
                        Text("${list.size}", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
        if (showAlbumsSection) {
            item(span = Full) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenAllAlbums() }
                        .padding(start = 20.dp, end = 12.dp, top = 24.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Albums",
                        color = fg,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Lihat semua album",
                        tint = Color.Gray,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            val visibleAlbums = if (albumsPreviewCount <= 0) sortedAlbums else sortedAlbums.take(albumsPreviewCount)
            items(visibleAlbums, key = { it.first }, span = { GridItemSpan(2) }) { (name, list) ->
                Column(Modifier.clickable { open(name) }) {
                    val coverMod = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Card)
                    val first = list.firstOrNull()
                    if (first != null) {
                        Tile(first, coverMod, false)
                    } else {
                        Box(coverMod, contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = Color.Gray.copy(alpha = 0.6f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    val titleText = albumDisplayTitle(name)
                    val subtitleText = albumDisplaySubtitle(name, list)
                    Text(titleText, color = fg, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
                    if (subtitleText != null) {
                        Text(subtitleText, color = Color.Gray.copy(alpha = 0.85f), fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                    }
                    Text("${list.size}", color = Color.Gray, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
                }
            }
        }
        if (showMemories) {
            item(span = Full) { Heading("Memories") }
            item(span = Full) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("No memories here yet", color = fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Memories will be organized when device is charging and screen is off", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
        if (showCreativity) {
            item(span = Full) { Heading("Creativity") }
            item(span = Full) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card)) {
                    MiuiListRow(Icons.Rounded.GridView, "Collage", Color(0xFF90CAF9)) {
                        activeCreativity = "Collage"
                    }
                    MiuiListRow(Icons.Rounded.Movie, "Video editor", Color(0xFFFFB74D)) {
                        activeCreativity = "Video editor"
                    }
                    MiuiListRow(Icons.Rounded.Videocam, "Clip", Color(0xFF9575CD)) {
                        activeCreativity = "Clip"
                    }
                }
            }
        }
        if (showMore) {
            item(span = Full) { Heading("More") }
            item(span = Full) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card)) {
                    MiuiListRow(Icons.Rounded.DeleteOutline, "Recently deleted", Color.White.copy(alpha = 0.85f)) {
                        showRecentlyDeleted = true
                    }
                }
            }
        }
        item(span = Full) {
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp)
                    .clip(RoundedCornerShape(16.dp)).background(Card)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text("Temporary Share Files", color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                CleanButton()
            }
        }
        item(span = Full) {
            Box(
                Modifier.fillMaxWidth().padding(top = 12.dp)
                    .clip(RoundedCornerShape(24.dp)).background(Card)
                    .clickable { showCustomSheet = true }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Customize", color = fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
        item(span = Full) {
            Text("© 2026 Azma Refanda TD Gallery", color = Color.Gray, fontSize = 12.sp,
                modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun MiuiListRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = fg, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.Gray)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MiuiCustomAlbumsSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { (context as ComponentActivity).getPreferences(Context.MODE_PRIVATE) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Custom", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Rearrange items or hide content", color = Color.Gray, fontSize = 12.sp)
                }
                IconButton(onClick = {
                    prefs.edit()
                        .putBoolean("showPinned", showPinned)
                        .putBoolean("showAlbumsSection", showAlbumsSection)
                        .putBoolean("showMemories", showMemories)
                        .putBoolean("showCreativity", showCreativity)
                        .putBoolean("showMore", showMore)
                        .apply()
                    onDismiss()
                }) { Icon(Icons.Rounded.Check, null, tint = Color.White) }
            }
            listOf(
                "Pinned" to (showPinned to { v: Boolean -> showPinned = v }),
                "Albums" to (showAlbumsSection to { v: Boolean -> showAlbumsSection = v }),
                "Memories" to (showMemories to { v: Boolean -> showMemories = v }),
                "Creativity" to (showCreativity to { v: Boolean -> showCreativity = v }),
                "More" to (showMore to { v: Boolean -> showMore = v })
            ).forEach { (title, pair) ->
                val (checked, setChecked) = pair
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF282828))
                        .clickable { setChecked(!checked) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DragHandle, null, tint = Color.Gray)
                    Spacer(Modifier.width(12.dp))
                    Text(title, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Box(
                        Modifier.size(22.dp).clip(CircleShape)
                            .background(if (checked) MiuiBlue else Color.Transparent)
                            .border(1.5.dp, if (checked) MiuiBlue else Color.Gray, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF282828))
                    .clickable {
                        showPinned = true; showAlbumsSection = true; showMemories = true; showCreativity = true; showMore = true
                    }.padding(14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text("Reset", color = MiuiBlue, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun MiuiSettingsScreen(onBack: () -> Unit, onOpenTeleDrive: () -> Unit) {
    var selectBestPhoto by remember { mutableStateOf(true) }
    var onThisDay by remember { mutableStateOf(true) }
    var recognizeText by remember { mutableStateOf(true) }
    var convertHeif by remember { mutableStateOf(false) }
    var showAlbumsCountDialog by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Text("Gallery", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(start = 8.dp, bottom = 20.dp))

        // Header Backup TeleDrive (pengganti Google Photos)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF1A1A1A))
                .clickable(onClick = onOpenTeleDrive).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = MiuiBlue, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(if (signedIn) "TeleDrive Backup is on" else "TeleDrive Backup is off", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Back up your photos and videos with TeleDrive", color = Color.Gray, fontSize = 13.sp)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Color.Gray)
        }

        Spacer(Modifier.height(20.dp))
        Text("Gallery's picks", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        MiuiSwitchRow("Select best photo", "Analyze similar photos and mark best shots", selectBestPhoto) { selectBestPhoto = it }
        MiuiSwitchRow("On this day", "Get reminded of moments captured on this day", onThisDay) { onThisDay = it }

        Spacer(Modifier.height(16.dp))
        Text("Browse", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        MiuiSwitchRow("Recognize text on images", "Recognize text displayed on images", recognizeText) { recognizeText = it }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A1A1A))
                .clickable { showAlbumsCountDialog = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Albums shown on main tab", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (albumsPreviewCount <= 0) "Show all albums" else "Show $albumsPreviewCount albums (default: 3)",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
            Text(
                if (albumsPreviewCount <= 0) "All" else "$albumsPreviewCount",
                color = MiuiBlue,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(end = 4.dp)
            )
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.Gray)
        }

        Spacer(Modifier.height(16.dp))
        Text("Send", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        MiuiSwitchRow("Convert HEIF before sending", "Convert HEIF images to JPEG before sending", convertHeif) { convertHeif = it }

        Spacer(Modifier.height(20.dp))
        Text("About", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        val settingsContext = LocalContext.current
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF1A1A1A))
                .clickable {
                    runCatching {
                        settingsContext.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/azdeebo"))
                        )
                    }
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = "Instagram", tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Instagram", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text("@azdeebo", color = Color.Gray, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.Gray)
        }
    }

    if (showAlbumsCountDialog) {
        var tempCount by remember { mutableIntStateOf(if (albumsPreviewCount <= 0) 0 else albumsPreviewCount) }
        AlertDialog(
            onDismissRequest = { showAlbumsCountDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color(0xFF1C1C1C),
            title = { Text("Albums on main tab", color = Color.White, fontWeight = FontWeight.Medium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        "Atur jumlah album yang ditampilkan di tab utama sebelum menekan panah >.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF282828)).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = {
                            tempCount = if (tempCount <= 0) 3 else (tempCount - 1).coerceAtLeast(1)
                        }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", tint = Color.White)
                        }
                        Text(
                            if (tempCount <= 0) "All" else "$tempCount",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = {
                            tempCount = if (tempCount <= 0) 3 else (tempCount + 1).coerceAtMost(30)
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah", tint = Color.White)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3 to "3", 6 to "6", 9 to "9", 12 to "12", 0 to "All").forEach { (valCount, label) ->
                            val selected = tempCount == valCount
                            Box(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) MiuiBlue else Color(0xFF282828))
                                    .clickable { tempCount = valCount }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        albumsPreviewCount = tempCount
                        showAlbumsCountDialog = false
                    }
                ) {
                    Text("Save", color = MiuiBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    shape = RoundedCornerShape(14.dp),
                    onClick = { showAlbumsCountDialog = false }
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }
}

@Composable
private fun MiuiSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color.Gray, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MiuiBlue, checkedThumbColor = Color.White)
        )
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

@Composable
private fun MiuiRecentlyDeletedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            IconButton(onClick = {
                Toast.makeText(context, "Semua item di Recently deleted dibersihkan", Toast.LENGTH_SHORT).show()
            }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Semua", tint = Color.White)
            }
        }
        Text(
            "Recently deleted",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
        )
        Text(
            "Items will be permanently deleted after 30 days.",
            color = Color.Gray,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 24.dp)
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = Color.Gray.copy(alpha = 0.5f),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text("No recently deleted items", color = Color.Gray, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun MiuiCreativityScreen(mode: String, cloudFiles: List<DriveFile>, onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedLayout by remember { mutableStateOf("2x2 Grid") }
    var clipDuration by remember { mutableStateOf("3s / photo") }
    val layouts = listOf("2 Side-by-Side", "2x2 Grid", "1 Large + 2 Small")
    val durations = listOf("2s / photo", "3s / photo", "5s / photo")

    Column(
        Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().padding(horizontal = 16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                "Save",
                color = MiuiBlue,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    Toast.makeText(context, "$mode berhasil disiapkan (${picks.size.coerceAtLeast(1)} item)", Toast.LENGTH_SHORT).show()
                    onBack()
                }.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        Text(
            mode,
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier.padding(start = 8.dp, bottom = 16.dp)
        )
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(Color(0xFF141414)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    when (mode) {
                        "Video editor" -> Icons.Rounded.Movie
                        "Clip" -> Icons.Rounded.Videocam
                        else -> Icons.Rounded.GridView
                    },
                    contentDescription = mode,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    when (mode) {
                        "Video editor" -> "Video Editor Ready"
                        "Clip" -> "Slideshow Clip ($clipDuration)"
                        else -> "Collage Layout: $selectedLayout"
                    },
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (picks.isNotEmpty()) "${picks.size} item dipilih dari galeri" else "Pilih foto/video dari galeri atau gunakan file terbaru",
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val options = if (mode == "Clip") durations else layouts
            options.forEach { opt ->
                val isSelected = if (mode == "Clip") clipDuration == opt else selectedLayout == opt
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) MiuiBlue else Color(0xFF1F1F1F))
                        .clickable {
                            if (mode == "Clip") clipDuration = opt else selectedLayout = opt
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        opt,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MiuiAllAlbumsScreen(
    albums: List<Pair<String, List<Media>>>,
    moreAlbumsCount: Int,
    sortMode: String,
    onSortModeChange: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenMoreAlbums: () -> Unit,
    onMoveToMoreAlbums: (List<String>) -> Unit,
    onCreateAlbum: (String) -> Unit
) {
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newAlbumName by remember { mutableStateOf("") }
    var reorderTarget by remember { mutableStateOf<String?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedKeys = emptySet()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
            .padding(horizontal = 14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (selectionMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        selectionMode = false
                        selectedKeys = emptySet()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Batal", tint = Color.White)
                    }
                    Text("${selectedKeys.size} dipilih", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            selectedKeys = if (selectedKeys.size == albums.size) emptySet()
                            else albums.map { it.first }.toSet()
                        }
                    ) {
                        Text(
                            if (selectedKeys.size == albums.size) "Kosongkan" else "Semua",
                            color = MiuiBlue,
                            fontSize = 13.sp
                        )
                    }
                    TextButton(
                        shape = RoundedCornerShape(14.dp),
                        enabled = selectedKeys.isNotEmpty(),
                        onClick = {
                            onMoveToMoreAlbums(selectedKeys.toList())
                            selectionMode = false
                            selectedKeys = emptySet()
                        }
                    ) {
                        Text(
                            "Pindahkan",
                            color = if (selectedKeys.isNotEmpty()) MiuiBlue else Color.Gray,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        selectionMode = true
                        selectedKeys = emptySet()
                    }) {
                        Icon(Icons.Rounded.Checklist, contentDescription = "Pilih album", tint = Color.White)
                    }
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.Rounded.Sort, contentDescription = "Sort", tint = Color.White)
                        }
                        MiuiRoundedMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            listOf("Date created", "Date modified", "Name", "Custom").forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            mode,
                                            color = if (sortMode == mode) MiuiBlue else Color.White,
                                            fontSize = 14.sp
                                        )
                                    },
                                    trailingIcon = {
                                        if (sortMode == mode) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MiuiBlue, modifier = Modifier.size(18.dp))
                                        }
                                    },
                                    onClick = {
                                        onSortModeChange(mode)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create album", tint = Color.White)
                    }
                }
            }
        }
        Text(
            "Albums",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier.padding(start = 8.dp, bottom = if (sortMode == "Custom" && !selectionMode) 4.dp else 14.dp)
        )
        if (selectionMode) {
            Text(
                "Pilih album lalu ketuk Pindahkan untuk masuk ke More albums",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
            )
        } else if (sortMode == "Custom") {
            Text(
                "Tahan album untuk mengubah urutan atau memindahkan ke More albums",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(albums, key = { it.first }) { (name, items) ->
                val isSelected = name in selectedKeys
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = {
                                if (selectionMode) {
                                    selectedKeys = if (isSelected) selectedKeys - name else selectedKeys + name
                                } else {
                                    onOpenAlbum(name)
                                }
                            },
                            onLongClick = {
                                if (selectionMode) {
                                    selectedKeys = if (isSelected) selectedKeys - name else selectedKeys + name
                                } else if (sortMode == "Custom") {
                                    reorderTarget = name
                                } else {
                                    selectionMode = true
                                    selectedKeys = setOf(name)
                                }
                            }
                        )
                        .padding(bottom = 4.dp)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1C1C1C))
                            .then(
                                if (isSelected) Modifier.border(2.dp, MiuiBlue, RoundedCornerShape(14.dp))
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val first = items.firstOrNull()
                        if (first != null) {
                            Tile(first, Modifier.fillMaxSize(), clickable = false)
                        } else {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = Color.Gray.copy(alpha = 0.6f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        if (selectionMode) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) MiuiBlue else Color.Black.copy(alpha = 0.55f))
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                    val titleText = albumDisplayTitle(name)
                    val subtitleText = albumDisplaySubtitle(name, items)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        titleText,
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 1
                    )
                    if (subtitleText != null) {
                        Text(
                            subtitleText,
                            color = Color.Gray.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            maxLines = 1
                        )
                    }
                    Text(
                        "${items.size}",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        maxLines = 1
                    )
                }
            }
            item(span = Full) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF1A1A1A))
                        .clickable { onOpenMoreAlbums() }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("More albums", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (moreAlbumsCount == 0) "Belum ada album" else "$moreAlbumsCount album disembunyikan dari All photos",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.Gray)
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color(0xFF1C1C1C),
            title = { Text("Create an album", color = Color.White, fontWeight = FontWeight.Medium) },
            text = {
                OutlinedTextField(
                    value = newAlbumName,
                    onValueChange = { newAlbumName = it },
                    placeholder = { Text("Album name", color = Color.Gray) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        val trimmed = newAlbumName.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreateAlbum(trimmed)
                            newAlbumName = ""
                        }
                        showCreateDialog = false
                    }
                ) {
                    Text("Create", color = MiuiBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    shape = RoundedCornerShape(14.dp),
                    onClick = { showCreateDialog = false }
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    reorderTarget?.let { target ->
        val names = albums.map { it.first }
        val index = names.indexOf(target)
        AlertDialog(
            onDismissRequest = { reorderTarget = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color(0xFF1C1C1C),
            title = { Text("Atur \"${albumDisplayTitle(target)}\"", color = Color.White, fontWeight = FontWeight.Medium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF282828))
                            .clickable(enabled = index > 0) {
                                val mutable = names.toMutableList()
                                mutable.removeAt(index)
                                mutable.add(index - 1, target)
                                onReorder(mutable)
                                reorderTarget = null
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, null, tint = if (index > 0) Color.White else Color.Gray)
                        Spacer(Modifier.width(12.dp))
                        Text("Geser maju", color = if (index > 0) Color.White else Color.Gray, fontSize = 14.sp)
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF282828))
                            .clickable(enabled = index in 0 until names.lastIndex) {
                                val mutable = names.toMutableList()
                                mutable.removeAt(index)
                                mutable.add(index + 1, target)
                                onReorder(mutable)
                                reorderTarget = null
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = if (index in 0 until names.lastIndex) Color.White else Color.Gray)
                        Spacer(Modifier.width(12.dp))
                        Text("Geser mundur", color = if (index in 0 until names.lastIndex) Color.White else Color.Gray, fontSize = 14.sp)
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF282828))
                            .clickable {
                                onMoveToMoreAlbums(listOf(target))
                                reorderTarget = null
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = MiuiBlue)
                        Spacer(Modifier.width(12.dp))
                        Text("Pindahkan ke More albums", color = MiuiBlue, fontSize = 14.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(shape = RoundedCornerShape(14.dp), onClick = { reorderTarget = null }) {
                    Text("Tutup", color = Color.Gray)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MiuiMoreAlbumsScreen(
    albums: List<Pair<String, List<Media>>>,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onRestoreFromMoreAlbums: (List<String>) -> Unit
) {
    var selectionMode by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedKeys = emptySet()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
            .padding(horizontal = 14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (selectionMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        selectionMode = false
                        selectedKeys = emptySet()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Batal", tint = Color.White)
                    }
                    Text("${selectedKeys.size} dipilih", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            selectedKeys = if (selectedKeys.size == albums.size) emptySet()
                            else albums.map { it.first }.toSet()
                        }
                    ) {
                        Text(
                            if (selectedKeys.size == albums.size) "Kosongkan" else "Semua",
                            color = MiuiBlue,
                            fontSize = 13.sp
                        )
                    }
                    TextButton(
                        shape = RoundedCornerShape(14.dp),
                        enabled = selectedKeys.isNotEmpty(),
                        onClick = {
                            onRestoreFromMoreAlbums(selectedKeys.toList())
                            selectionMode = false
                            selectedKeys = emptySet()
                        }
                    ) {
                        Text(
                            "Keluarkan",
                            color = if (selectedKeys.isNotEmpty()) MiuiBlue else Color.Gray,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                if (albums.isNotEmpty()) {
                    IconButton(onClick = {
                        selectionMode = true
                        selectedKeys = emptySet()
                    }) {
                        Icon(Icons.Rounded.Checklist, contentDescription = "Pilih album", tint = Color.White)
                    }
                }
            }
        }
        Text(
            "More albums",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
        )
        Text(
            "Album di sini disembunyikan dari All photos. Tahan album untuk mengeluarkan.",
            color = Color.Gray,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 14.dp)
        )
        if (albums.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada album di More albums", color = Color.Gray, fontSize = 14.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(albums, key = { it.first }) { (name, items) ->
                    val isSelected = name in selectedKeys
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = {
                                    if (selectionMode) {
                                        selectedKeys = if (isSelected) selectedKeys - name else selectedKeys + name
                                    } else {
                                        onOpenAlbum(name)
                                    }
                                },
                                onLongClick = {
                                    selectionMode = true
                                    selectedKeys = if (isSelected) selectedKeys - name else selectedKeys + name
                                }
                            )
                            .padding(bottom = 4.dp)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1C1C1C))
                                .then(
                                    if (isSelected) Modifier.border(2.dp, MiuiBlue, RoundedCornerShape(14.dp))
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val first = items.firstOrNull()
                            if (first != null) {
                                Tile(first, Modifier.fillMaxSize(), clickable = false)
                            } else {
                                Icon(
                                    Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = Color.Gray.copy(alpha = 0.6f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            if (selectionMode) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) MiuiBlue else Color.Black.copy(alpha = 0.55f))
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                        val titleText = albumDisplayTitle(name)
                        val subtitleText = albumDisplaySubtitle(name, items)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            titleText,
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            maxLines = 1
                        )
                        if (subtitleText != null) {
                            Text(
                                subtitleText,
                                color = Color.Gray.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                maxLines = 1
                            )
                        }
                        Text(
                            "${items.size}",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
