package com.drdisagree.teledrive.desktop.media

import com.drew.imaging.ImageMetadataReader
import com.drew.metadata.Metadata
import com.drew.metadata.exif.ExifDirectoryBase
import com.drew.metadata.exif.ExifIFD0Directory
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File

/**
 * ImageIO hands out the pixels as they are stored. Phones store a photo the way the sensor was held
 * and note the turn it needs in the EXIF orientation, a value from 1 to 8.
 */
object ExifOrientation {

    private const val NORMAL = 1

    fun of(file: File): Int = orientation { ImageMetadataReader.readMetadata(file) }

    fun of(bytes: ByteArray): Int =
        orientation { ImageMetadataReader.readMetadata(ByteArrayInputStream(bytes)) }

    private fun orientation(read: () -> Metadata): Int = runCatching {
        read().getFirstDirectoryOfType(ExifIFD0Directory::class.java)
            ?.getInteger(ExifDirectoryBase.TAG_ORIENTATION)
    }.getOrNull() ?: NORMAL

    fun apply(image: BufferedImage, orientation: Int): BufferedImage {
        val width = image.width.toDouble()
        val height = image.height.toDouble()

        val transform = when (orientation) {
            2 -> AffineTransform(-1.0, 0.0, 0.0, 1.0, width, 0.0)
            3 -> AffineTransform(-1.0, 0.0, 0.0, -1.0, width, height)
            4 -> AffineTransform(1.0, 0.0, 0.0, -1.0, 0.0, height)
            5 -> AffineTransform(0.0, 1.0, 1.0, 0.0, 0.0, 0.0)
            6 -> AffineTransform(0.0, 1.0, -1.0, 0.0, height, 0.0)
            7 -> AffineTransform(0.0, -1.0, -1.0, 0.0, height, width)
            8 -> AffineTransform(0.0, -1.0, 1.0, 0.0, 0.0, width)
            else -> return image
        }

        val sidesSwap = orientation >= 5
        val type = if (image.colorModel.hasAlpha()) {
            BufferedImage.TYPE_INT_ARGB
        } else {
            BufferedImage.TYPE_INT_RGB
        }

        return BufferedImage(
            if (sidesSwap) image.height else image.width,
            if (sidesSwap) image.width else image.height,
            type
        ).also { upright ->
            val graphics = upright.createGraphics()
            graphics.drawImage(image, transform, null)
            graphics.dispose()
        }
    }
}
