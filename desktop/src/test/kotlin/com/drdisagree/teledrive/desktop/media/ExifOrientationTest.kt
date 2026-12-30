package com.drdisagree.teledrive.desktop.media

import java.awt.Color
import java.awt.image.BufferedImage
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ExifOrientationTest {

    private val dir = Files.createTempDirectory("orientation").toFile()

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun everyOrientationComesOutUpright() {
        val stored = ExifJpeg.picture(listOf(RED, GREEN, BLUE, WHITE), 8, 4)
        val upright = mapOf(
            1 to listOf(RED, GREEN, BLUE, WHITE),
            2 to listOf(GREEN, RED, WHITE, BLUE),
            3 to listOf(WHITE, BLUE, GREEN, RED),
            4 to listOf(BLUE, WHITE, RED, GREEN),
            5 to listOf(RED, BLUE, GREEN, WHITE),
            6 to listOf(BLUE, RED, WHITE, GREEN),
            7 to listOf(WHITE, GREEN, BLUE, RED),
            8 to listOf(GREEN, WHITE, RED, BLUE)
        )

        upright.forEach { (orientation, quarters) ->
            val expected = if (orientation < 5) {
                ExifJpeg.picture(quarters, 8, 4)
            } else {
                ExifJpeg.picture(quarters, 4, 8)
            }

            assertEquals(
                "orientation $orientation",
                pixels(expected),
                pixels(ExifOrientation.apply(stored, orientation))
            )
        }
    }

    @Test
    fun unknownOrientationLeavesThePictureAlone() {
        val picture = ExifJpeg.picture(listOf(RED, GREEN, BLUE, WHITE), 8, 4)

        assertSame(picture, ExifOrientation.apply(picture, 0))
        assertSame(picture, ExifOrientation.apply(picture, 9))
    }

    @Test
    fun orientationIsReadFromTheFileAndItsBytes() {
        val bytes = ExifJpeg.of(listOf(RED, GREEN, BLUE, WHITE), 8, 4, orientation = 6)
        val file = dir.resolve("photo.jpg").apply { writeBytes(bytes) }

        assertEquals(6, ExifOrientation.of(bytes))
        assertEquals(6, ExifOrientation.of(file))
    }

    @Test
    fun fileWithoutExifCountsAsUpright() {
        val file = dir.resolve("note.txt").apply { writeText("not an image") }

        assertEquals(1, ExifOrientation.of(file))
    }

    private fun pixels(image: BufferedImage): List<List<Int>> =
        (0 until image.height).map { y -> (0 until image.width).map { x -> image.getRGB(x, y) } }

    private companion object {
        val RED: Color = Color.RED
        val GREEN: Color = Color.GREEN
        val BLUE: Color = Color.BLUE
        val WHITE: Color = Color.WHITE
    }
}
