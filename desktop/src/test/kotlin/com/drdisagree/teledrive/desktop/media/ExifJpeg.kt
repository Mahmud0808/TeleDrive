package com.drdisagree.teledrive.desktop.media

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import javax.imageio.ImageIO

/** A jpeg of four coloured quarters, with the orientation a camera would write next to them. */
internal object ExifJpeg {

    private const val START_OF_IMAGE = 2
    private const val ORIENTATION_TAG = 0x0112
    private const val TYPE_SHORT = 3

    fun of(quarters: List<Color>, width: Int, height: Int, orientation: Int): ByteArray {
        val jpeg = ByteArrayOutputStream().use { output ->
            ImageIO.write(picture(quarters, width, height), "jpg", output)
            output.toByteArray()
        }
        val exif = exif(orientation)

        return bytes {
            write(jpeg, 0, START_OF_IMAGE)
            writeShort(0xFFE1); writeShort(exif.size + 2); write(exif)
            write(jpeg, START_OF_IMAGE, jpeg.size - START_OF_IMAGE)
        }
    }

    fun picture(quarters: List<Color>, width: Int, height: Int): BufferedImage {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()

        quarters.forEachIndexed { index, color ->
            graphics.color = color
            graphics.fillRect(index % 2 * width / 2, index / 2 * height / 2, width / 2, height / 2)
        }
        graphics.dispose()

        return image
    }

    private fun exif(orientation: Int): ByteArray = bytes {
        writeBytes("Exif"); writeShort(0)
        writeBytes("MM"); writeShort(42); writeInt(8)
        writeShort(1)
        writeShort(ORIENTATION_TAG); writeShort(TYPE_SHORT); writeInt(1); writeShort(orientation); writeShort(0)
        writeInt(0)
    }

    private fun bytes(block: DataOutputStream.() -> Unit): ByteArray =
        ByteArrayOutputStream().also { DataOutputStream(it).use(block) }.toByteArray()
}
