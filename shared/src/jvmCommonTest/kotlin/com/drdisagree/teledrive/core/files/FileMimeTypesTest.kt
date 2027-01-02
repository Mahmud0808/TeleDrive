package com.drdisagree.teledrive.core.files

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileMimeTypesTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `TypeScript source is text`() {
        listOf("index.ts", "index.d.ts", "UPPER.TS", "module.mts").forEach { name ->
            assertEquals(name, MimeTypes.PLAIN_TEXT, FileMimeTypes.of(file(name, CODE.toByteArray())))
        }
    }

    @Test
    fun `an empty ts file is text`() {
        assertEquals(MimeTypes.PLAIN_TEXT, FileMimeTypes.of(file("empty.ts", ByteArray(0))))
    }

    @Test
    fun `a recording is video for every packet size`() {
        PACKET_SIZES.forEach { packetSize ->
            val recording = file("show$packetSize.ts", packets(packetSize, firstSync = 4))

            assertEquals(MimeTypes.TRANSPORT_STREAM, FileMimeTypes.of(recording))
        }
    }

    @Test
    fun `a recording that starts in the middle of a packet is video`() {
        val recording = file("cut.mts", packets(PACKET_SIZES.first(), firstSync = 900))

        assertEquals(MimeTypes.TRANSPORT_STREAM, FileMimeTypes.of(recording))
    }

    @Test
    fun `the given name decides the type of an imported copy`() {
        val copy = file("import-1.tmp", CODE.toByteArray())

        assertEquals(MimeTypes.PLAIN_TEXT, FileMimeTypes.of(copy, "index.ts"))
    }

    @Test
    fun `a file that cannot be read keeps the type of its name`() {
        assertEquals(MimeTypes.TRANSPORT_STREAM, FileMimeTypes.of(File(folder.root, "gone.ts")))
    }

    @Test
    fun `other extensions are never checked`() {
        assertEquals(MimeTypes.TRANSPORT_STREAM, FileMimeTypes.of(file("a.m2ts", CODE.toByteArray())))
        assertEquals("video/x-msvideo", FileMimeTypes.of(file("a.avi", CODE.toByteArray())))
    }

    @Test
    fun `a known text type is kept over a video type`() {
        val video = MimeTypes.TRANSPORT_STREAM

        assertEquals(MimeTypes.PLAIN_TEXT, TypeScriptNames.keepingText(MimeTypes.PLAIN_TEXT, video))
        assertEquals(video, TypeScriptNames.keepingText(video, video))
        assertEquals(video, TypeScriptNames.keepingText(null, video))
        assertEquals("image/png", TypeScriptNames.keepingText(MimeTypes.PLAIN_TEXT, "image/png"))
    }

    private fun file(name: String, content: ByteArray): File =
        folder.newFile(name).apply { writeBytes(content) }

    private fun packets(packetSize: Int, firstSync: Int) = ByteArray(firstSync + packetSize * PACKETS).also { bytes ->
        repeat(PACKETS) { packet -> bytes[firstSync + packet * packetSize] = SYNC_BYTE }
    }

    private companion object {
        const val PACKETS = 20
        const val SYNC_BYTE: Byte = 0x47
        val PACKET_SIZES = listOf(188, 192, 204)
        val CODE = "export declare function GetGroup(G: GG): Promise<GGG>;\n".repeat(200)
    }
}
