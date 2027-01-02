package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

class DesktopChannelPhotoPreparer : ChannelPhotoPreparer {

    override fun prepare(source: File, target: File): Boolean = runCatching {
        val original = ImageIO.read(source) ?: return false

        val side = minOf(original.width, original.height)
        val left = (original.width - side) / 2
        val top = (original.height - side) / 2
        val size = minOf(side, ChannelPhotoPreparer.SIZE)

        val output = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
        val graphics = output.createGraphics()

        graphics.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_BICUBIC
        )
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

        graphics.drawImage(
            original,
            0, 0, size, size,
            left, top, left + side, top + side,
            Color.WHITE,
            null
        )
        graphics.dispose()

        writeJpeg(ExifOrientation.apply(output, ExifOrientation.of(source)), target)
    }.getOrDefault(false)

    override fun encode(pixels: IntArray, width: Int, height: Int, target: File): Boolean =
        runCatching {
            val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
            image.setRGB(0, 0, width, height, pixels, 0, width)
            writeJpeg(image, target)
        }.getOrDefault(false)

    private fun writeJpeg(image: BufferedImage, target: File): Boolean {
        val writer = ImageIO.getImageWritersByFormatName("jpg").asSequence().firstOrNull()
            ?: return false

        target.parentFile?.mkdirs()
        ImageIO.createImageOutputStream(target).use { stream ->
            writer.output = stream
            val params = writer.defaultWriteParam.apply {
                compressionMode = ImageWriteParam.MODE_EXPLICIT
                compressionQuality = ChannelPhotoPreparer.JPEG_QUALITY / 100f
            }

            writer.write(null, IIOImage(image, null, null), params)
            writer.dispose()
        }

        return target.length() > 0
    }
}
