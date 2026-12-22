package com.drdisagree.teledrive.desktop.ui

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Test

class IconFileEncoderTest {

    private val source = BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB).apply {
        createGraphics().apply {
            color = Color.BLUE
            fillOval(0, 0, 512, 512)
            dispose()
        }
    }

    private fun decode(bytes: ByteArray, offset: Int, length: Int): BufferedImage =
        ImageIO.read(ByteArrayInputStream(bytes, offset, length))

    @Test
    fun `ico holds every size as a readable png`() {
        val bytes = IconFileEncoder.ico(source)
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

        assertEquals(0, buffer.getShort(0).toInt())
        assertEquals(1, buffer.getShort(2).toInt())

        val count = buffer.getShort(4).toInt()
        val sizes = (0 until count).map { index ->
            val entry = 6 + index * 16
            val side = (bytes[entry].toInt() and 0xFF).let { if (it == 0) 256 else it }
            val length = buffer.getInt(entry + 8)
            val offset = buffer.getInt(entry + 12)
            val image = decode(bytes, offset, length)

            assertEquals(side, image.width)
            assertEquals(side, image.height)
            side
        }

        assertEquals(listOf(16, 24, 32, 48, 64, 128, 256), sizes)
    }

    @Test
    fun `icns entries add up and decode`() {
        val bytes = IconFileEncoder.icns(source)
        val buffer = ByteBuffer.wrap(bytes)

        assertEquals("icns", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals(bytes.size, buffer.getInt(4))

        var position = 8
        val types = mutableListOf<String>()
        while (position < bytes.size) {
            val type = String(bytes, position, 4, Charsets.US_ASCII)
            val length = buffer.getInt(position + 4)
            val image = decode(bytes, position + 8, length - 8)
            assertEquals(image.width, image.height)
            types += type
            position += length
        }

        assertEquals(bytes.size, position)
        assertEquals(
            listOf("icp4", "icp5", "ic11", "ic12", "ic07", "ic13", "ic08", "ic14", "ic09"),
            types
        )
    }

    @Test
    fun `smaller sources skip larger sizes`() {
        val small = IconFileEncoder.scaled(source, 256)
        val bytes = IconFileEncoder.ico(small)
        assertEquals(7, ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).getShort(4).toInt())

        val icns = IconFileEncoder.icns(small)
        assertEquals(icns.size, ByteBuffer.wrap(icns).getInt(4))
    }

    @Test
    fun `extension follows the platform`() {
        assertEquals("ico", IconFileEncoder.extensionFor("Windows 11"))
        assertEquals("icns", IconFileEncoder.extensionFor("Mac OS X"))
        assertEquals("png", IconFileEncoder.extensionFor("Linux"))
    }
}
