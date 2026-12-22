package com.drdisagree.teledrive.core.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File

class AndroidChannelPhotoPreparer : ChannelPhotoPreparer {

    override fun prepare(source: File, target: File): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        val shortest = minOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (shortest / (sample * 2) >= ChannelPhotoPreparer.SIZE) sample *= 2

        val decoded = BitmapFactory.decodeFile(
            source.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return false

        val side = minOf(decoded.width, decoded.height)
        val size = minOf(side, ChannelPhotoPreparer.SIZE)
        val matrix = Matrix().apply {
            val scale = size.toFloat() / side
            postScale(scale, scale)
            postRotate(rotationOf(source).toFloat())
        }

        val squared = Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side,
            side,
            matrix,
            true
        )
        writeJpeg(squared, target)
    }.getOrDefault(false)

    override fun encode(pixels: IntArray, width: Int, height: Int, target: File): Boolean =
        runCatching {
            writeJpeg(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888), target)
        }.getOrDefault(false)

    private fun rotationOf(source: File): Int = runCatching {
        when (
            ExifInterface(source).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }.getOrDefault(0)

    private fun writeJpeg(bitmap: Bitmap, target: File): Boolean {
        target.parentFile?.mkdirs()
        target.outputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, ChannelPhotoPreparer.JPEG_QUALITY, output)
        }

        return target.length() > 0
    }
}
