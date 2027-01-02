package com.drdisagree.teledrive.desktop.media

import java.awt.Color
import java.awt.image.BufferedImage
import java.nio.file.Files
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopChannelPhotoPreparerTest {

    private val preparer = DesktopChannelPhotoPreparer()
    private val dir = Files.createTempDirectory("drive-photo").toFile()

    @Test
    fun wideImageIsCroppedToACentredSquare() {
        val source = dir.resolve("wide.png")
        val image = BufferedImage(2000, 1000, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()

        graphics.color = Color.RED
        graphics.fillRect(0, 0, 500, 1000)
        graphics.color = Color.BLUE
        graphics.fillRect(500, 0, 1000, 1000)
        graphics.color = Color.RED
        graphics.fillRect(1500, 0, 500, 1000)
        graphics.dispose()

        ImageIO.write(image, "png", source)

        val target = dir.resolve("out.jpg")
        assertTrue(preparer.prepare(source, target))

        val result = ImageIO.read(target)
        assertEquals(640, result.width)
        assertEquals(640, result.height)

        val corner = Color(result.getRGB(5, 5))
        assertTrue(corner.blue > 200 && corner.red < 60)
    }

    @Test
    fun photoTakenUprightStaysUpright() {
        val quarters = listOf(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE)
        val source = dir.resolve("photo.jpg").apply {
            writeBytes(ExifJpeg.of(quarters, 1000, 800, orientation = 6))
        }

        val target = dir.resolve("upright.jpg")
        assertTrue(preparer.prepare(source, target))

        val corner = Color(ImageIO.read(target).getRGB(20, 20))
        assertTrue(corner.blue > 200 && corner.red < 60)
    }

    @Test
    fun smallImageIsNotEnlarged() {
        val source = dir.resolve("small.png")
        ImageIO.write(BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB), "png", source)

        val target = dir.resolve("small.jpg")
        assertTrue(preparer.prepare(source, target))

        assertEquals(200, ImageIO.read(target).width)
    }

    @Test
    fun unreadableFileFails() {
        val source = dir.resolve("broken.png").apply { writeText("not an image") }
        assertFalse(preparer.prepare(source, dir.resolve("broken.jpg")))
    }

    @Test
    fun pixelsAreEncoded() {
        val pixels = IntArray(64 * 64) { 0xFF00FF00.toInt() }
        val target = dir.resolve("pixels.jpg")

        assertTrue(preparer.encode(pixels, 64, 64, target))
        assertEquals(64, ImageIO.read(target).width)
    }
}
