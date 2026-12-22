package com.drdisagree.teledrive.presentation

import android.app.Activity
import android.content.ContentValues
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import com.drdisagree.teledrive.R
import kotlinx.coroutines.*

/** Built-in editor with three tabs: Crop, Filter and Adjust. Saves a copy, never the original. */
class EditActivity : Activity() {
    private val scope = MainScope()
    private var base: Bitmap? = null
    private var turns = 0
    private var flip = false
    private var ratio = 0f
    private var filter = 0
    private var bright = 0
    private var contrast = 100
    private var saturation = 100
    private var tab = 0
    private lateinit var preview: ImageView
    private lateinit var panel: FrameLayout
    private lateinit var tabs: LinearLayout

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun round(color: Int, radius: Int = 40) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun chip(label: String, selected: Boolean, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 14f
        setTextColor(if (selected) 0xFF0B0B0F.toInt() else 0xFFD0D2DA.toInt())
        background = round(if (selected) 0xFFFFFFFF.toInt() else 0xFF1F2026.toInt())
        setPadding(dp(20), dp(10), dp(20), dp(10))
        setOnClickListener { action() }
    }

    private fun row(vararg chips: TextView) = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        addView(LinearLayout(context).apply {
            setPadding(dp(16), dp(8), dp(16), dp(8))
            chips.forEach { addView(it, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8) }) }
        })
    }

    private fun slider(name: String, value: Int, change: (Int) -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(6), dp(24), dp(2))
        addView(TextView(context).apply { text = name; setTextColor(0xFF9EA2B0.toInt()); textSize = 12f })
        addView(SeekBar(context).apply {
            max = 200
            progress = value
            progressTintList = ColorStateList.valueOf(-1)
            thumbTintList = ColorStateList.valueOf(-1)
            progressBackgroundTintList = ColorStateList.valueOf(0x33FFFFFF)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, v: Int, user: Boolean) {
                    if (user) { change(v); render() }
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        })
    }

    private fun showPanel() {
        panel.removeAllViews()
        tabs.removeAllViews()
        listOf("Crop", "Filter", "Adjust").forEachIndexed { index, name ->
            tabs.addView(TextView(this).apply {
                text = name
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(if (tab == index) -1 else 0xFF6F7385.toInt())
                setPadding(0, dp(14), 0, dp(14))
                setOnClickListener { tab = index; showPanel() }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        panel.addView(when (tab) {
            0 -> row(
                chip("Original", ratio == 0f) { ratio = 0f; showPanel(); render() },
                chip("1:1", ratio == 1f) { ratio = 1f; showPanel(); render() },
                chip("4:3", ratio == 4f / 3) { ratio = 4f / 3; showPanel(); render() },
                chip("16:9", ratio == 16f / 9) { ratio = 16f / 9; showPanel(); render() },
                chip("Rotate", false) { turns = (turns + 1) % 4; render() },
                chip("Flip", false) { flip = !flip; render() }
            )
            1 -> row(*listOf("Original", "Mono", "Warm", "Cool", "Vivid").mapIndexed { i, name ->
                chip(name, filter == i) { filter = i; showPanel(); render() }
            }.toTypedArray())
            else -> LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(slider("Brightness", bright + 100) { bright = it - 100 })
                addView(slider("Contrast", contrast) { contrast = it })
                addView(slider("Saturation", saturation) { saturation = it })
            }
        }, FrameLayout.LayoutParams(-1, -2))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri: Uri = intent.data ?: return finish()
        preview = ImageView(this)
        panel = FrameLayout(this)
        tabs = LinearLayout(this)

        val top = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(4), dp(16), dp(4))
            addView(ImageButton(context).apply {
                setImageResource(R.drawable.ic_g_back)
                background = null
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
            addView(TextView(context).apply {
                text = "Edit"
                textSize = 18f
                setTextColor(-1)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(TextView(context).apply {
                text = "Save"
                setTextColor(0xFF0B0F1F.toInt())
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(0xFF7C8CFF.toInt(), 0xFF2DD4BF.toInt())
                ).apply { cornerRadius = dp(40).toFloat() }
                setPadding(dp(22), dp(9), dp(22), dp(9))
                setOnClickListener { save() }
            })
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(0xFF0B0B0F.toInt())
            addView(top)
            addView(preview, LinearLayout.LayoutParams(-1, 0, 1f).apply { setMargins(dp(12), dp(8), dp(12), dp(8)) })
            addView(panel, LinearLayout.LayoutParams(-1, -2))
            addView(tabs, LinearLayout.LayoutParams(-1, -2))
        }
        setContentView(root)
        showPanel()
        scope.launch {
            base = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)!!.use {
                        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })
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
            4 -> colors.setSaturation(1.5f)
        }
        colors.postConcat(ColorMatrix().apply { setSaturation(saturation / 100f) })
        val c = contrast / 100f
        val shift = (-0.5f * c + 0.5f) * 255f + bright * 1.2f
        colors.postConcat(ColorMatrix(floatArrayOf(
            c, 0f, 0f, 0f, shift,
            0f, c, 0f, 0f, shift,
            0f, 0f, c, 0f, shift,
            0f, 0f, 0f, 1f, 0f
        )))
        val finished = Bitmap.createBitmap(out.width, out.height, Bitmap.Config.ARGB_8888)
        Canvas(finished).drawBitmap(out, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(colors) })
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
                    val target = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
                    contentResolver.openOutputStream(target)!!.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                }.isSuccess
            }
            toast(if (ok) "Saved a copy to Pictures/Gallery" else "Couldn't save")
            if (ok) finish()
        }
    }
}
