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
import android.view.Gravity
import android.widget.*
import androidx.core.content.FileProvider
import com.drdisagree.teledrive.core.media.LocalStreamServer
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

        stage = FrameLayout(this)
        stage.addView(ProgressBar(this), FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        val bar = LinearLayout(this)
        fun button(label: String, action: () -> Unit) = bar.addView(Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 12f
            setOnClickListener {
                runCatching(action).onFailure { toast("Not available for this file") }
            }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        button("Share") { withUri { uri, type -> share(this, uri, type.startsWith("video")) } }
        if (id == null) {
            button("Edit") { withUri { uri, type -> open(Intent.ACTION_EDIT, uri, type) } }
            button("♡") { favorite() }
            button("Delete") { trash() }
        } else {
            button("Download") {
                scope.launch { transfers.enqueueDownload(id) }
                toast("Download queued")
            }
        }
        button("More") { more(bar) }

        val root = FrameLayout(this)
        root.setPadding(0, 0, 0, 0)
        root.fitsSystemWindows = true
        root.addView(stage, FrameLayout.LayoutParams(-1, -1))
        root.addView(bar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setContentView(root)

        scope.launch {
            runCatching {
                val file = id?.let { files.getFiles(listOf(it)).first() }
                cloud = file
                val url = file?.let {
                    server.serve(it.name, it.mimeType, checkNotNull(sources.sourceFor(it)))
                }
                if (video) showVideo(url?.let(Uri::parse) ?: local!!) else showImage(url)
            }.onFailure {
                if (it is CancellationException) throw it
                toast("Couldn't open this file")
                finish()
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun showVideo(uri: Uri) {
        val view = VideoView(this)
        view.setMediaController(MediaController(this).also { it.setAnchorView(view) })
        view.setVideoURI(uri)
        stage.removeAllViews()
        stage.addView(view, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        view.start()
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
        stage.addView(image)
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
        val current = contentResolver.query(
            uri, arrayOf(MediaStore.MediaColumns.IS_FAVORITE), null, null, null
        )?.use { it.moveToFirst() && it.getInt(0) == 1 } ?: false
        val request = MediaStore.createFavoriteRequest(contentResolver, listOf(uri), !current)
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
        if (requestCode == 2) finish() else toast("Favorite updated")
    }

    private fun more(anchor: android.view.View) {
        val menu = PopupMenu(this, anchor, Gravity.END)
        val items = buildList {
            add("Details")
            if (!video) addAll(listOf("Set as wallpaper", "Rotate view", "Google Lens"))
            if (local != null && Build.VERSION.SDK_INT >= 29) add("Add to album")
            add("Cast")
        }
        items.forEach { menu.menu.add(it) }
        menu.setOnMenuItemClickListener { item ->
            when (item.title) {
                "Details" -> details()
                "Set as wallpaper" -> withUri { uri, type -> open(Intent.ACTION_ATTACH_DATA, uri, type) }
                "Rotate view" -> stage.getChildAt(0)?.let {
                    it.rotation += 90f
                    val scale = if (it.rotation % 180f == 0f) 1f else it.width.toFloat() / it.height
                    it.scaleX = scale
                    it.scaleY = scale
                }
                "Google Lens" -> withUri { uri, type ->
                    open(Intent.ACTION_SEND, uri, type, "com.google.android.googlequicksearchbox")
                }
                "Add to album" -> askAlbum()
                "Cast" -> runCatching { startActivity(Intent(Settings.ACTION_CAST_SETTINGS)) }
                    .onFailure { toast("Cast isn't available") }
            }
            true
        }
        menu.show()
    }

    private fun details() {
        var name = cloud?.name.orEmpty()
        var size = cloud?.sizeBytes ?: 0L
        var time = cloud?.modifiedAt ?: 0L
        if (cloud == null) contentResolver.query(local!!, null, null, null, null)?.use {
            if (!it.moveToFirst()) return@use
            name = it.getString(it.getColumnIndexOrThrow("_display_name"))
            size = it.getLong(it.getColumnIndexOrThrow("_size"))
            val date = it.getColumnIndex("date_modified")
            if (date >= 0) time = it.getLong(date) * 1000
        }
        val text = "$name\n${Formatter.formatFileSize(this, size)}" +
            (if (time > 0) "\n" + DateFormat.getMediumDateFormat(this).format(time) else "") +
            "\n" + if (cloud != null) "Stored in TeleDrive" else "On this phone"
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
