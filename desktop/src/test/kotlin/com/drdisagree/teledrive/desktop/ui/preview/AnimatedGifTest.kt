package com.drdisagree.teledrive.desktop.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageTypeSpecifier
import javax.imageio.metadata.IIOMetadataNode
import org.jetbrains.compose.animatedimage.animate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AnimatedGifTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `a multi frame gif decodes as animated`() {
        val image = decodeAnimatedGif(gif(java.awt.Color.RED, java.awt.Color.BLUE))

        assertNotNull(image)
        assertEquals(2, image!!.codec.frameCount)
    }

    @Test
    fun `a single frame gif stays a still image`() {
        assertNull(decodeAnimatedGif(gif(java.awt.Color.RED)))
    }

    @Test
    fun `a gif file decodes from disk`() {
        val file = File.createTempFile("anim", ".gif").apply {
            writeBytes(gif(java.awt.Color.RED, java.awt.Color.BLUE))
            deleteOnExit()
        }

        assertNotNull(decodeAnimatedGif(file))
    }

    @Test
    fun `frames advance over time`() {
        val image = decodeAnimatedGif(gif(java.awt.Color.RED, java.awt.Color.BLUE))!!

        rule.mainClock.autoAdvance = false
        rule.setContent {
            Image(image.animate(), null, Modifier.size(20.dp).testTag("gif"))
        }

        rule.waitForIdle()
        assertEquals(Color.Red, centerColor())

        rule.mainClock.advanceTimeBy(250)
        rule.waitForIdle()
        assertEquals(Color.Blue, centerColor())
    }

    private fun centerColor(): Color {
        val pixels = rule.onNodeWithTag("gif").captureToImage().toPixelMap()
        val color = pixels[pixels.width / 2, pixels.height / 2]
        return Color(color.red, color.green, color.blue)
    }

    private fun gif(vararg colors: java.awt.Color): ByteArray {
        val writer = ImageIO.getImageWritersByFormatName("gif").next()
        val out = ByteArrayOutputStream()

        ImageIO.createImageOutputStream(out).use { stream ->
            writer.output = stream
            writer.prepareWriteSequence(null)

            colors.forEach { color ->
                val frame = BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB).apply {
                    createGraphics().apply { this.color = color; fillRect(0, 0, 8, 8); dispose() }
                }

                val metadata = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(frame), null)
                val format = metadata.nativeMetadataFormatName
                val root = metadata.getAsTree(format) as IIOMetadataNode
                val control = root.getElementsByTagName("GraphicControlExtension").item(0) as IIOMetadataNode

                control.setAttribute("delayTime", "20")
                control.setAttribute("disposalMethod", "none")
                metadata.setFromTree(format, root)

                writer.writeToSequence(IIOImage(frame, null, metadata), null)
            }

            writer.endWriteSequence()
        }

        writer.dispose()
        return out.toByteArray()
    }
}
