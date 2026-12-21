package com.drdisagree.teledrive.presentation

import android.app.Activity
import android.content.ContentValues
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import kotlinx.coroutines.*

/** Small built-in editor: rotate, flip, crop ratio, filters and brightness. Saves a copy. */
class EditActivity : Activity() {
    private val scope = MainScope()
    private var base: Bitmap? = null
    private var turns = 0
    private var flip = false
    private var ratio = 0f
    private var filter = 0
    private var bright = 0
    private lateinit var preview: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri: Uri = intent.data ?: return finish()
        preview = ImageView(this)
        val tools = LinearLayout(this)
        fun chip(label: String, action: () -> Unit) = tools.addView(Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action(); render() }
        })
        chip("Rotate") { turns = (turns + 1) % 4 }
        chip("Flip") { flip = !flip }
        chip("Original") { ratio = 0f }
        chip("1:1") { ratio = 1f }
        chip("4:3") { ratio = 4f / 3 }
        chip("16:9") { ratio = 16f / 9 }
        chip("Normal") { filter = 0 }
        chip("Mono") { filter = 1 }
        chip("Warm") { filter = 2 }
        chip("Cool") { filter = 3 }
        chip("Vivid") { filter = 4 }
        val slider = SeekBar(this).apply {
            max = 200
            progress = 100
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, user: Boolean) {
                    bright = value - 100
                    if (user) render()
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        }
        val save = Button(this).apply {
            text = "Save copy"
            setOnClickListener { save() }
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(HorizontalScrollView(this@EditActivity).apply { addView(tools) })
            addView(slider)
            addView(save)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(-16777216)
            addView(preview, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(panel, LinearLayout.LayoutParams(-1, -2, 0f).apply { gravity = Gravity.BOTTOM })
        }
        setContentView(root)
        scope.launch {
            base = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)!!.use {
                        BitmapFactory.decodeStream(
                            it,
                            null,
                            BitmapFactory.Options().apply { inSampleSize = 2 }
                        )
                    }
                }.getOrNull()
            }
            if (base == null) {
                toast("Couldn't open this photo")
                finish()
            } else {
                render()
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun result(): Bitmap? {
        val source = base ?: return null
        val matrix = Matrix().apply {
            postRotate(turns * 90f)
            if (flip) postScale(-1f, 1f)
        }
        var out = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (ratio > 0f) {
            val wide = out.width.toFloat() / out.height
            val w = if (wide > ratio) (out.height * ratio).toInt() else out.width
            val h = if (wide > ratio) out.height else (out.width / ratio).toInt()
            out = Bitmap.createBitmap(out, (out.width - w) / 2, (out.height - h) / 2, w, h)
        }
        val colors = ColorMatrix()
        when (filter) {
            1 -> colors.setSaturation(0f)
            2 -> colors.setScale(1.1f, 1f, 0.88f, 1f)
            3 -> colors.setScale(0.9f, 1f, 1.1f, 1f)
            4 -> colors.setSaturation(1.6f)
        }
        val shift = bright.toFloat() * 1.2f
        colors.postConcat(
            ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, shift,
                    0f, 1f, 0f, 0f, shift,
                    0f, 0f, 1f, 0f, shift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        val finished = Bitmap.createBitmap(out.width, out.height, Bitmap.Config.ARGB_8888)
        Canvas(finished).drawBitmap(
            out,
            0f,
            0f,
            Paint().apply { colorFilter = ColorMatrixColorFilter(colors) }
        )
        return finished
    }

    private fun render() = preview.setImageBitmap(result())

    private fun save() {
        val bitmap = result() ?: return
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val values = ContentValues().apply {
                        put("_display_name", "edit_${System.currentTimeMillis()}.jpg")
                        put("mime_type", "image/jpeg")
                        put("relative_path", "Pictures/Gallery")
                    }
                    val target =
                        contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
                    contentResolver.openOutputStream(target)!!.use {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)
                    }
                }.isSuccess
            }
            toast(if (ok) "Saved a copy to Pictures/Gallery" else "Couldn't save")
            if (ok) finish()
        }
    }
}
