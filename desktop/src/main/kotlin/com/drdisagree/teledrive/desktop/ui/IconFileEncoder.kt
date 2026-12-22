package com.drdisagree.teledrive.desktop.ui

import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.imageio.ImageIO

object IconFileEncoder {

    private val ICO_SIZES = listOf(16, 24, 32, 48, 64, 128, 256)

    private val ICNS_TYPES = listOf(
        "icp4" to 16,
        "icp5" to 32,
        "ic11" to 32,
        "ic12" to 64,
        "ic07" to 128,
        "ic13" to 256,
        "ic08" to 256,
        "ic14" to 512,
        "ic09" to 512
    )

    fun extensionFor(osName: String): String {
        val os = osName.lowercase()
        return when {
            os.contains("win") -> "ico"
            os.contains("mac") -> "icns"
            else -> "png"
        }
    }

    fun encode(source: BufferedImage, extension: String): ByteArray = when (extension) {
        "ico" -> ico(source)
        "icns" -> icns(source)
        else -> png(source)
    }

    fun ico(source: BufferedImage): ByteArray {
        val images = ICO_SIZES.filter { it <= source.width }.map { it to png(scaled(source, it)) }

        val header = ByteBuffer.allocate(6 + 16 * images.size).order(ByteOrder.LITTLE_ENDIAN)
        header.putShort(0).putShort(1).putShort(images.size.toShort())

        var offset = header.capacity()
        images.forEach { (size, bytes) ->
            val side = if (size >= 256) 0 else size
            header.put(side.toByte()).put(side.toByte()).put(0).put(0)
            header.putShort(1).putShort(32)
            header.putInt(bytes.size).putInt(offset)
            offset += bytes.size
        }

        return ByteArrayOutputStream().apply {
            write(header.array())
            images.forEach { write(it.second) }
        }.toByteArray()
    }

    fun icns(source: BufferedImage): ByteArray {
        val entries = ICNS_TYPES.filter { it.second <= source.width }.map { (type, size) ->
            val bytes = png(scaled(source, size))

            ByteBuffer.allocate(8 + bytes.size)
                .put(type.toByteArray(Charsets.US_ASCII))
                .putInt(8 + bytes.size)
                .put(bytes)
                .array()
        }

        val total = 8 + entries.sumOf { it.size }
        return ByteArrayOutputStream().apply {
            write(ByteBuffer.allocate(8).put("icns".toByteArray(Charsets.US_ASCII)).putInt(total).array())
            entries.forEach { write(it) }
        }.toByteArray()
    }

    fun png(image: BufferedImage): ByteArray =
        ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()

    fun scaled(source: BufferedImage, size: Int): BufferedImage {
        var current = source
        while (current.width / 2 >= size) {
            current = resize(current, current.width / 2)
        }

        return if (current.width == size) current else resize(current, size)
    }

    private fun resize(image: BufferedImage, size: Int): BufferedImage {
        val target = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val graphics = target.createGraphics()

        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

        graphics.drawImage(image, 0, 0, size, size, null)
        graphics.dispose()

        return target
    }
}
