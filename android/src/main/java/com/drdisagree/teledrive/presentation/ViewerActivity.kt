package com.drdisagree.teledrive.presentation

import android.app.Activity
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import kotlin.concurrent.thread

/** Opens a photo or video that another app (camera, file manager) hands over. */
class ViewerActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data ?: return finish()
        val type = intent.type ?: contentResolver.getType(uri).orEmpty()
        if (type.startsWith("video/")) showVideo(uri) else showImage(uri)
        val button = android.widget.Button(this).apply {
            text = "Share"
            setOnClickListener { share(this@ViewerActivity, uri, type.startsWith("video/")) }
        }
        val top = FrameLayout.LayoutParams(-2, -2, android.view.Gravity.TOP or android.view.Gravity.END)
        top.topMargin = (40 * resources.displayMetrics.density).toInt()
        addContentView(button, top)
    }

    private fun showVideo(uri: Uri) {
        val video = VideoView(this)
        video.setMediaController(MediaController(this).also { it.setAnchorView(video) })
        video.setVideoURI(uri)
        val center = FrameLayout.LayoutParams(-1, -2, android.view.Gravity.CENTER)
        setContentView(FrameLayout(this).apply { addView(video, center) })
        video.start()
    }

    private fun showImage(uri: Uri) {
        val image = ImageView(this)
        setContentView(image)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return image.setImageURI(uri)
        val max = maxOf(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)
        thread {
            val result = runCatching {
                val source = ImageDecoder.createSource(contentResolver, uri)
                ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                    val longest = maxOf(info.size.width, info.size.height)
                    if (longest > max) decoder.setTargetSampleSize((longest + max - 1) / max)
                }
            }
            runOnUiThread {
                result.onSuccess {
                    image.setImageDrawable(it)
                    (it as? android.graphics.drawable.Animatable)?.start()
                }.onFailure {
                    Toast.makeText(this, "Couldn't open this photo", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }
    }
}
