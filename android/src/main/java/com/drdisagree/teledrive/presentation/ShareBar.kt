package com.drdisagree.teledrive.presentation

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.core.media.MediaSourceFactory
import com.drdisagree.teledrive.domain.model.DriveFile
import java.io.File
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

data class Pick(val uri: Uri, val video: Boolean, val cloud: DriveFile?, val backedUp: Boolean = false)

val picks = mutableStateMapOf<Uri, Pick>()

/** Set when another app opened Gallery to choose a photo or video. */
var pickerMode = false
var pickerMultiple = false
var onPick: (List<Pick>) -> Unit = {}

/** Items of the screen being browsed, so the viewer can swipe between them. */
var viewerQueue: List<Pick> = emptyList()

fun togglePick(pick: Pick) {
    if (picks.remove(pick.uri) == null) picks[pick.uri] = pick
}

private fun shareDir(context: Context) = File(context.cacheDir, "share")

/** Removes temporary share files older than [maxAge] milliseconds. */
fun cleanShared(context: Context, maxAge: Long = 24 * 60 * 60 * 1000L) {
    val limit = System.currentTimeMillis() - maxAge
    shareDir(context).listFiles()?.forEach {
        if (it.lastModified() <= limit) it.deleteRecursively()
    }
}

@Composable
fun CleanButton() {
    val context = LocalContext.current
    var ask by remember { mutableStateOf(false) }
    Text("Delete temporary share files", color = Color(0xFF1E88E5),
        modifier = Modifier.clickable { ask = true }.padding(8.dp))
    if (ask) AlertDialog(
        onDismissRequest = { ask = false },
        title = { Text("Delete temporary files?") },
        text = { Text("Copies prepared for sharing will be removed. Your photos are not affected.") },
        confirmButton = {
            TextButton(onClick = {
                cleanShared(context, 0)
                ask = false
                Toast.makeText(context, "Temporary files deleted", Toast.LENGTH_SHORT).show()
            }) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = { ask = false }) { Text("Cancel") } }
    )
}

@Composable
fun ShareBar(modifier: Modifier) {
    val context = LocalContext.current
    val sources: MediaSourceFactory = koinInject()
    val server: LocalStreamServer = koinInject()
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    var label by remember { mutableStateOf("") }
    var progress by remember { mutableFloatStateOf(0f) }

    fun start() {
        val chosen = picks.values.toList()
        job = scope.launch {
            try {
                val total = chosen.sumOf { it.cloud?.sizeBytes ?: 0L }.coerceAtLeast(1L)
                var done = 0L
                progress = 0f
                val uris = chosen.mapIndexed { index, pick ->
                    val file = pick.cloud ?: return@mapIndexed pick.uri
                    label = "Preparing ${index + 1} of ${chosen.size}"
                    val folder = File(shareDir(context), file.id.replace('/', '_'))
                    val target = File(folder, file.name.replace('/', '_'))
                    if (target.length() != file.sizeBytes) {
                        val source = checkNotNull(sources.sourceFor(file))
                        val url = server.serve(file.name, file.mimeType, source)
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
                                        done += read
                                        progress = done.toFloat() / total
                                    }
                                }
                            }
                        }
                        check(target.length() == file.sizeBytes)
                    } else done += file.sizeBytes
                    folder.setLastModified(System.currentTimeMillis())
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                }
                val type = when {
                    chosen.all { it.video } -> "video/*"
                    chosen.none { it.video } -> "image/*"
                    else -> "*/*"
                }
                val send = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE)
                    .setType(type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (uris.size == 1) send.putExtra(Intent.EXTRA_STREAM, uris[0])
                else send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                send.clipData = ClipData.newRawUri(null, uris[0]).apply {
                    uris.drop(1).forEach { addItem(ClipData.Item(it)) }
                }
                context.startActivity(Intent.createChooser(send, "Share"))
                picks.clear()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Toast.makeText(context, "Couldn't prepare the files. Try again.", Toast.LENGTH_LONG).show()
            } finally {
                job = null
            }
        }
    }

    BackHandler(picks.isNotEmpty()) { picks.clear() }
    if (picks.isNotEmpty()) Row(
        modifier.padding(bottom = 16.dp).clip(RoundedCornerShape(32.dp)).background(Color(0xF2242424))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = { picks.clear() }) { Text("Cancel", color = Color.White) }
        Button(
            onClick = { if (pickerMode) onPick(picks.values.toList()) else start() },
            enabled = job == null, shape = RoundedCornerShape(24.dp)
        ) {
            Text((if (pickerMode) "Select (" else "Share (") + "${picks.size})")
        }
    }
    if (job != null) AlertDialog(
        onDismissRequest = {},
        title = { Text(label.ifEmpty { "Preparing" }) },
        text = { LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton(onClick = {
                job?.cancel()
                job = null
            }) { Text("Cancel") }
        }
    )
}
