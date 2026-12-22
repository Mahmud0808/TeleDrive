package com.drdisagree.teledrive.presentation

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ContentValues
import android.content.Intent
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.text.format.DateFormat
import android.text.format.Formatter
import android.content.res.ColorStateList
import android.media.MediaPlayer
import android.text.format.DateUtils
import android.view.GestureDetector
import android.view.View
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.*
import com.drdisagree.teledrive.R
import androidx.core.content.FileProvider
import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.media.MediaSourceFactory
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import java.io.File
import java.net.URL
import java.nio.ByteBuffer
import kotlinx.coroutines.*
import org.koin.android.ext.android.inject

/** Photo and video screen. Cloud files are streamed, never saved unless asked. */
class ViewerActivity : Activity() {
    private val files: FileRepository by inject()
    private val transfers: TransferRepository by inject()
    private val sources: MediaSourceFactory by inject()
    private val server: LocalStreamServer by inject()
    private val telegram: TelegramClient by inject()
    private val scope = MainScope()

    private var cloud: DriveFile? = null
    private var local: Uri? = null
    private var video = false
    private lateinit var stage: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra("cloudId")
        local = intent.data
        if (id == null && local == null) return finish()
        video = (intent.type ?: local?.let(contentResolver::getType)).orEmpty().startsWith("video/")

        val pinch = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(d: ScaleGestureDetector): Boolean {
                zoomView()?.let { v ->
                    val next = (v.scaleX * d.scaleFactor).coerceIn(1f, 6f)
                    v.scaleX = next
                    v.scaleY = next
                }
                return true
            }
        })
        val taps = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean { toggle(); return true }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                zoomView()?.let { v ->
                    val target = if (v.scaleX > 1.05f) 1f else 2.5f
                    v.animate().scaleX(target).scaleY(target).translationX(0f).translationY(0f).setDuration(220)
                }
                return true
            }
            override fun onScroll(a: MotionEvent?, b: MotionEvent, dx: Float, dy: Float): Boolean {
                val v = zoomView() ?: return false
                if (v.scaleX <= 1.05f) return false
                val limitX = v.width * (v.scaleX - 1) / 2
                val limitY = v.height * (v.scaleY - 1) / 2
                v.translationX = (v.translationX - dx).coerceIn(-limitX, limitX)
                v.translationY = (v.translationY - dy).coerceIn(-limitY, limitY)
                return true
            }
            override fun onFling(a: MotionEvent?, b: MotionEvent, vx: Float, vy: Float): Boolean {
                val flat = zoomView()?.scaleX ?: 1f
                if (flat > 1.05f || Math.abs(vx) < 1200 || Math.abs(vx) < Math.abs(vy)) return false
                step(if (vx < 0) 1 else -1)
                return true
            }
        })
        stage = object : FrameLayout(this) {
            override fun dispatchTouchEvent(e: MotionEvent): Boolean {
                pinch.onTouchEvent(e)
                taps.onTouchEvent(e)
                super.dispatchTouchEvent(e)
                return true
            }
        }
        stage.addView(ProgressBar(this), FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        val bar = LinearLayout(this)
        fun button(icon: Int, label: String, action: () -> Unit) = icon(icon, label, action).also {
            bar.addView(it, LinearLayout.LayoutParams(0, dp(64), 1f))
        }
        button(R.drawable.ic_g_share, "Share") { withUri { uri, type -> share(this, uri, type.startsWith("video")) } }
        if (id == null) {
            button(R.drawable.ic_g_edit, "Edit") { startActivity(Intent(this, EditActivity::class.java).setData(local)) }
            heart = button(R.drawable.ic_g_heart, "Favorite") { favorite() }
            paintHeart()
            button(R.drawable.ic_g_trash, "Delete") { confirmTrash() }
        } else {
            button(R.drawable.ic_g_download, "Download") {
                scope.launch { transfers.enqueueDownload(id) }
                toast("Download queued")
            }
        }
        button(R.drawable.ic_g_more, "More") { more(bar) }

        heading = TextView(this).apply {
            setTextColor(-1)
            textSize = 18f
            setPadding(dp(8), 0, 0, 0)
        }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(icon(R.drawable.ic_g_back, "Back") { finish() }, LinearLayout.LayoutParams(dp(56), dp(64)))
        top.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(icon(R.drawable.ic_g_rotate, "Rotate") { rotate() }, LinearLayout.LayoutParams(dp(56), dp(64)))

        controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(12), dp(4))
            visibility = View.GONE
        }
        playBtn = icon(R.drawable.ic_g_play, "Play") {}
        muteBtn = icon(R.drawable.ic_g_volume, "Mute") {}
        seek = SeekBar(this).apply {
            progressTintList = ColorStateList.valueOf(-1)
            thumbTintList = ColorStateList.valueOf(-1)
            progressBackgroundTintList = ColorStateList.valueOf(0x55FFFFFF)
        }
        clock = TextView(this).apply { setTextColor(-1); textSize = 12f; setPadding(dp(4), 0, dp(4), 0) }
        controls.addView(playBtn, LinearLayout.LayoutParams(dp(44), dp(44)))
        controls.addView(seek, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(clock)
        controls.addView(muteBtn, LinearLayout.LayoutParams(dp(44), dp(44)))

        val root = FrameLayout(this)
        root.setBackgroundColor(-16777216)
        root.fitsSystemWindows = true
        root.addView(stage, FrameLayout.LayoutParams(-1, -1))
        root.addView(top, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        root.addView(bar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        root.addView(controls, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = dp(64) })
        setContentView(root)
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        var shown = true
        toggle = {
            shown = !shown
            listOfNotNull(top, bar, if (video) controls else null).forEach { view ->
                if (shown) view.visibility = android.view.View.VISIBLE
                view.animate().alpha(if (shown) 1f else 0f).setDuration(200)
                    .withEndAction { if (!shown) view.visibility = android.view.View.INVISIBLE }
            }
        }

        scope.launch {
            runCatching {
                val file = id?.let { files.getFiles(listOf(it)).first() }
                cloud = file
                val url = file?.let {
                    server.serve(
                        it.name, it.mimeType,
                        sources.sourceFor(it) ?: error("not fully synced yet, open TeleDrive once")
                    )
                }
                heading.text = info().let { (_, _, time) -> if (time > 0) DateFormat.format("MMMM d, yyyy\nHH:mm", time) else "" }
                if (video) showVideo(url?.let(Uri::parse) ?: local!!) else showImage(url)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val reason = error.message ?: error::class.simpleName
                // Streaming failed: show the small preview Telegram keeps, instead of closing
                val preview = cloud?.let { f ->
                    val chat = f.chatId
                    val message = f.messageId
                    if (chat == null || message == null) null
                    else runCatching { telegram.fetchThumbnail(chat, message) }.getOrNull()
                }?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
                Toast.makeText(this@ViewerActivity,
                    (if (preview != null) "Preview only: " else "Couldn't open this file: ") + reason,
                    Toast.LENGTH_LONG).show()
                if (preview == null) finish() else {
                    stage.removeAllViews()
                    stage.addView(ImageView(this@ViewerActivity).apply { setImageBitmap(preview) })
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private lateinit var controls: LinearLayout
    private lateinit var playBtn: ImageButton
    private lateinit var muteBtn: ImageButton
    private lateinit var seek: SeekBar
    private lateinit var clock: TextView

    /** Minimal player: play button and thin progress bar above the action bar. */
    private fun showVideo(uri: Uri) {
        val view = VideoView(this)
        stage.removeAllViews()
        stage.addView(view, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
        controls.visibility = View.VISIBLE
        var player: MediaPlayer? = null
        var muted = false
        var dragging = false
        fun time(ms: Int) = DateUtils.formatElapsedTime(ms / 1000L)
        view.setOnPreparedListener { mp ->
            player = mp
            seek.max = view.duration
            view.start()
            playBtn.setImageResource(R.drawable.ic_g_pause)
        }
        view.setOnCompletionListener { playBtn.setImageResource(R.drawable.ic_g_play) }
        view.setOnErrorListener { _, what, extra ->
            toast("This video can't be played here ($what/$extra)")
            true
        }
        playBtn.setOnClickListener {
            if (view.isPlaying) {
                view.pause()
                playBtn.setImageResource(R.drawable.ic_g_play)
            } else {
                view.start()
                playBtn.setImageResource(R.drawable.ic_g_pause)
            }
        }
        muteBtn.setOnClickListener {
            muted = !muted
            player?.setVolume(if (muted) 0f else 1f, if (muted) 0f else 1f)
            muteBtn.setImageResource(if (muted) R.drawable.ic_g_mute else R.drawable.ic_g_volume)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, user: Boolean) {
                if (user) view.seekTo(value)
            }
            override fun onStartTrackingTouch(bar: SeekBar) { dragging = true }
            override fun onStopTrackingTouch(bar: SeekBar) { dragging = false }
        })
        view.setVideoURI(uri)
        scope.launch {
            while (isActive) {
                if (view.duration > 0) {
                    if (!dragging) seek.progress = view.currentPosition
                    clock.text = "${time(view.currentPosition)} / ${time(view.duration)}"
                }
                delay(250)
            }
        }
    }

    private suspend fun showImage(url: String?) {
        val max = maxOf(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)
        val image = ImageView(this)
        if (Build.VERSION.SDK_INT >= 28) {
            val drawable = withContext(Dispatchers.IO) {
                val source = if (url == null) ImageDecoder.createSource(contentResolver, local!!)
                else ImageDecoder.createSource(ByteBuffer.wrap(URL(url).openStream().use { it.readBytes() }))
                ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                    val longest = maxOf(info.size.width, info.size.height)
                    if (longest > max) decoder.setTargetSampleSize((longest + max - 1) / max)
                }
            }
            image.setImageDrawable(drawable)
            (drawable as? Animatable)?.start()
        } else image.setImageURI(local)
        stage.removeAllViews()
        image.alpha = 0f
        stage.addView(image)
        image.animate().alpha(1f).setDuration(220)
    }

    /** Runs [action] with a shareable uri, fetching a temporary copy for cloud files. */
    private fun withUri(action: (Uri, String) -> Unit) {
        val type = if (video) "video/*" else "image/*"
        val file = cloud ?: return local?.let { action(it, type) } ?: Unit
        var job: Job? = null
        val dialog = AlertDialog.Builder(this)
            .setTitle("Preparing…")
            .setView(ProgressBar(this))
            .setCancelable(false)
            .setNegativeButton("Cancel") { _, _ -> job?.cancel() }
            .show()
        job = scope.launch {
            try {
                val folder = File(cacheDir, "share/${file.id.replace('/', '_')}")
                val target = File(folder, file.name.replace('/', '_'))
                if (target.length() != file.sizeBytes) {
                    val url = server.serve(file.name, file.mimeType, checkNotNull(sources.sourceFor(file)))
                    withContext(Dispatchers.IO) {
                        folder.mkdirs()
                        URL(url).openStream().use { input ->
                            target.outputStream().use { output ->
                                val buffer = ByteArray(64 * 1024)
                                while (true) {
                                    ensureActive()
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    output.write(buffer, 0, read)
                                }
                            }
                        }
                    }
                    check(target.length() == file.sizeBytes)
                }
                action(FileProvider.getUriForFile(this@ViewerActivity, "$packageName.fileprovider", target), type)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                toast("Couldn't prepare the file")
            } finally {
                dialog.dismiss()
            }
        }
    }

    private fun open(action: String, uri: Uri, type: String, app: String? = null) {
        val target = Intent(action)
        if (action == Intent.ACTION_SEND) target.setType(type).putExtra(Intent.EXTRA_STREAM, uri)
        else target.setDataAndType(uri, type)
        target.clipData = ClipData.newRawUri(null, uri)
        target.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (action == Intent.ACTION_EDIT) target.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        runCatching {
            startActivity(if (app != null) target.setPackage(app) else Intent.createChooser(target, null))
        }.onFailure { toast("No app can do this") }
    }

    private fun favorite() {
        if (Build.VERSION.SDK_INT < 30) return toast("Needs Android 11")
        val uri = local!!
        val request = MediaStore.createFavoriteRequest(contentResolver, listOf(uri), !isFavorite)
        startIntentSenderForResult(request.intentSender, 1, null, 0, 0, 0)
    }

    /** Moves to the system trash, so it can still be restored. */
    private fun trash() {
        if (Build.VERSION.SDK_INT < 30) return toast("Needs Android 11")
        val request = MediaStore.createTrashRequest(contentResolver, listOf(local!!), true)
        startIntentSenderForResult(request.intentSender, 2, null, 0, 0, 0)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != RESULT_OK) return
        if (requestCode == 2) finish() else { isFavorite = !isFavorite; paintHeart() }
    }

    private lateinit var heading: TextView
    private var heart: ImageButton? = null
    private var isFavorite = false

    private fun zoomView() = if (video) null else stage.getChildAt(0)

    private fun step(by: Int) {
        val queue = viewerQueue
        val here = queue.indexOfFirst { if (cloud != null) it.cloud?.id == cloud!!.id else it.uri == local }
        val next = queue.getOrNull(here + by)?.takeIf { here >= 0 } ?: return
        val type = if (next.video) "video/*" else "image/*"
        startActivity(Intent(this, ViewerActivity::class.java).apply {
            if (next.cloud != null) putExtra("cloudId", next.cloud.id).setType(type)
            else setDataAndType(next.uri, type)
        })
        @Suppress("DEPRECATION")
        if (by > 0) overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        else overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        finish()
    }

    private fun paintHeart() {
        if (Build.VERSION.SDK_INT >= 30 && local != null) isFavorite = runCatching {
            contentResolver.query(local!!, arrayOf(MediaStore.MediaColumns.IS_FAVORITE), null, null, null)
                ?.use { it.moveToFirst() && it.getInt(0) == 1 } ?: false
        }.getOrDefault(false)
        heart?.setColorFilter(if (isFavorite) 0xFFFF3B5C.toInt() else -1)
        heart?.setImageResource(if (isFavorite) R.drawable.ic_g_heart_fill else R.drawable.ic_g_heart)
    }

    private fun confirmTrash() {
        AlertDialog.Builder(this).setTitle("Move to trash?")
            .setMessage("This item will be moved to the trash and can be restored from there.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Move to trash") { _, _ -> trash() }.show()
    }
    private var toggle: () -> Unit = {}

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun icon(res: Int, label: String, action: () -> Unit) = ImageButton(this).apply {
        setImageResource(res)
        contentDescription = label
        val ripple = android.util.TypedValue()
        context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true)
        setBackgroundResource(ripple.resourceId)
        setOnClickListener { runCatching(action).onFailure { toast("Not available for this file") } }
    }

    private fun rotate() {
        if (video) return
        stage.getChildAt(0)?.let {
            val angle = it.rotation + 90f
            val scale = if (angle % 180f == 0f) 1f else it.width.toFloat() / it.height
            it.animate().rotation(angle).scaleX(scale).scaleY(scale).setDuration(250)
        }
    }

    /** Rounded dark menu in the style of the phone gallery. */
    private fun more(anchor: android.view.View) {
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(8))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xF22C2C2E.toInt())
                cornerRadius = dp(20).toFloat()
            }
        }
        val menu = PopupWindow(list, dp(240), -2, true)
        fun item(title: String, action: () -> Unit) = list.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(-1)
            setPadding(dp(24), dp(14), dp(24), dp(14))
            setOnClickListener {
                menu.dismiss()
                runCatching(action).onFailure { toast("Not available for this file") }
            }
        }, LinearLayout.LayoutParams(-1, -2))
        if (local != null && Build.VERSION.SDK_INT >= 29) item("Add to album") { askAlbum() }
        if (!video) item("Set as wallpaper") {
            withUri { uri, type -> open(Intent.ACTION_ATTACH_DATA, uri, type) }
        }
        item("Details") { details() }
        if (!video) item("Google Lens") {
            withUri { uri, type -> open(Intent.ACTION_SEND, uri, type, "com.google.android.googlequicksearchbox") }
        }
        item("Cast") { startActivity(Intent(Settings.ACTION_CAST_SETTINGS)) }
        menu.animationStyle = android.R.style.Animation_Dialog
        menu.showAtLocation(anchor, Gravity.BOTTOM or Gravity.END, dp(16), dp(120))
    }

    private fun info(): Triple<String, Long, Long> {
        cloud?.let { return Triple(it.name, it.sizeBytes, it.modifiedAt) }
        var result = Triple("", 0L, 0L)
        runCatching {
            contentResolver.query(local!!, null, null, null, null)?.use {
                if (!it.moveToFirst()) return@use
                fun column(name: String) = it.getColumnIndex(name)
                result = Triple(
                    it.getString(column("_display_name")).orEmpty(),
                    it.getLong(column("_size")),
                    if (column("date_modified") >= 0) it.getLong(column("date_modified")) * 1000 else 0L
                )
            }
        }
        return result
    }

    private fun details() {
        val (name, size, time) = info()
        val text = "$name\n${Formatter.formatFileSize(this, size)}" +
            (if (time > 0) "\n" + DateFormat.getMediumDateFormat(this).format(time) else "") +
            "\n" + when {
                cloud != null -> "Cloud only (stored in TeleDrive)"
                viewerQueue.firstOrNull { it.uri == local }?.backedUp == true -> "On this phone and backed up to TeleDrive"
                else -> "On this phone only (not backed up)"
            }
        AlertDialog.Builder(this).setTitle("Details").setMessage(text)
            .setPositiveButton("OK", null).show()
    }

    /** Copies the file into Pictures/<album>; the original stays where it is. */
    private fun askAlbum() {
        val input = EditText(this)
        AlertDialog.Builder(this).setTitle("Copy to album").setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Copy") { _, _ ->
                val album = input.text.toString().trim().replace('/', '_')
                if (album.isNotEmpty()) copyTo(album)
            }.show()
    }

    private fun copyTo(album: String) {
        val source = local ?: return
        scope.launch {
            val done = withContext(Dispatchers.IO) {
                runCatching {
                    val values = ContentValues().apply {
                        put("_display_name", "copy_${System.currentTimeMillis()}")
                        put("mime_type", contentResolver.getType(source))
                        put("relative_path", "Pictures/$album")
                    }
                    val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    val copy = contentResolver.insert(base, values)!!
                    contentResolver.openInputStream(source)!!.use { input ->
                        contentResolver.openOutputStream(copy)!!.use { input.copyTo(it) }
                    }
                }.isSuccess
            }
            toast(if (done) "Copied to $album" else "Couldn't copy")
        }
    }
}
