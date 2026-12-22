package com.drdisagree.teledrive.core.media

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.file.Files

class AudioArtworkTest {

    private val workDir: File = Files.createTempDirectory("artwork").toFile()
    private val image = byteArrayOf(9, 8, 7, 6, 5)

    @After
    fun tearDown() {
        workDir.deleteRecursively()
    }

    @Test
    fun `mp3 cover comes from the id3 apic frame`() {
        val frameBody = bytes {
            writeByte(0)
            writeBytes("image/jpeg"); writeByte(0)
            writeByte(3)
            writeBytes("front"); writeByte(0)
            write(image)
        }

        val tag = bytes {
            writeBytes("TIT2"); writeInt(3); writeShort(0); writeByte(0); writeBytes("hi")
            writeBytes("APIC"); writeInt(frameBody.size); writeShort(0); write(frameBody)
        }

        val file = write("a.mp3", bytes {
            writeBytes("ID3"); writeByte(3); writeByte(0); writeByte(0)
            write(syncSafe(tag.size))
            write(tag)
            write(ByteArray(16))
        })

        assertArrayEquals(image, AudioArtwork.extract(file))
    }

    @Test
    fun `flac cover comes from the picture block`() {
        val picture = bytes {
            writeInt(3)
            writeInt(9); writeBytes("image/png")
            writeInt(0)
            writeInt(1); writeInt(1); writeInt(24); writeInt(0)
            writeInt(image.size); write(image)
        }

        val file = write("a.flac", bytes {
            writeBytes("fLaC")
            write(byteArrayOf(0, 0, 0, 2)); write(ByteArray(2))
            write(byteArrayOf(0x86.toByte())); write(int24(picture.size)); write(picture)
        })

        assertArrayEquals(image, AudioArtwork.extract(file))
    }

    @Test
    fun `m4a cover comes from the covr atom`() {
        val data = atom("data", bytes { writeInt(13); writeInt(0); write(image) })
        val meta = atom("meta", bytes { writeInt(0); write(atom("ilst", atom("covr", data))) })
        val file = write("a.m4a", bytes {
            write(atom("ftyp", "M4A ".toByteArray()))
            write(atom("mdat", ByteArray(32)))
            write(atom("moov", atom("udta", meta)))
        })

        assertArrayEquals(image, AudioArtwork.extract(file))
    }

    @Test
    fun `audio without art gives nothing`() {
        assertNull(AudioArtwork.extract(write("a.wav", "RIFF0000WAVE".toByteArray())))
    }

    private fun atom(type: String, body: ByteArray): ByteArray = bytes {
        writeInt(body.size + 8); writeBytes(type); write(body)
    }

    private fun syncSafe(value: Int) = byteArrayOf(
        (value shr 21 and 0x7F).toByte(), (value shr 14 and 0x7F).toByte(),
        (value shr 7 and 0x7F).toByte(), (value and 0x7F).toByte()
    )

    private fun int24(value: Int) = byteArrayOf(
        (value shr 16).toByte(), (value shr 8).toByte(), value.toByte()
    )

    private fun bytes(block: DataOutputStream.() -> Unit): ByteArray =
        ByteArrayOutputStream().also { DataOutputStream(it).use(block) }.toByteArray()

    private fun write(name: String, content: ByteArray): File =
        File(workDir, name).apply { writeBytes(content) }
}
