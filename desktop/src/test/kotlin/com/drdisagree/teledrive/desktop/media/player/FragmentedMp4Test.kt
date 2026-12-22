package com.drdisagree.teledrive.desktop.media.player

import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetSocketAddress
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FragmentedMp4Test {

    @Test
    fun `a fragmented recording is detected from its moov`() {
        assertTrue(FragmentedMp4.isFragmented(file(fragmented()).absolutePath))
    }

    @Test
    fun `a regular mp4 is left alone`() {
        assertFalse(FragmentedMp4.isFragmented(file(regularFastStart()).absolutePath))
        assertFalse(FragmentedMp4.isFragmented(file(regularMoovAtEnd()).absolutePath))
    }

    @Test
    fun `a moof before any moov counts as fragmented`() {
        assertTrue(FragmentedMp4.isFragmented(file(box("ftyp", ByteArray(8)) + box("moof", ByteArray(8))).absolutePath))
    }

    @Test
    fun `broken or missing files are not fragmented`() {
        assertFalse(FragmentedMp4.isFragmented(file(byteArrayOf(0, 0, 0, 2, 1, 2)).absolutePath))
        assertFalse(FragmentedMp4.isFragmented(File("missing.mp4").absolutePath))
        assertArrayEquals(emptyArray<String>(), FragmentedMp4.playbackOptions("missing.mp4"))
    }

    @Test
    fun `fragmented files play with the avformat demuxer`() {
        assertArrayEquals(arrayOf(":demux=avformat"), FragmentedMp4.playbackOptions(file(fragmented()).absolutePath))
        assertEquals(0, FragmentedMp4.playbackOptions(file(regularFastStart()).absolutePath).size)
    }

    @Test
    fun `a streamed file is checked with range requests`() {
        val bytes = fragmented()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/v") { exchange ->
                val (start, end) = exchange.requestHeaders.getFirst("Range")
                    .removePrefix("bytes=")
                    .split("-")
                    .map { it.toInt() }
                val last = minOf(end, bytes.size - 1)
                val body = bytes.copyOfRange(start, last + 1)

                exchange.responseHeaders.add("Content-Range", "bytes $start-$last/${bytes.size}")
                exchange.sendResponseHeaders(206, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }

            start()
        }

        try {
            assertTrue(FragmentedMp4.isFragmented("http://127.0.0.1:${server.address.port}/v"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `a non mp4 header is rejected without reading far into the file`() {
        val mkv = byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()) + ByteArray(60)
        val offsets = mutableListOf<Long>()

        assertFalse(FragmentedMp4.isFragmented { offset, count ->
            offsets += offset
            if (offset >= mkv.size) null else mkv.copyOfRange(offset.toInt(), minOf(mkv.size, offset.toInt() + count))
        })

        assertEquals(listOf(0L), offsets)
    }

    @Test
    fun `an oversized box ends the check quietly`() {
        val huge = byteArrayOf(0, 0, 0, 1) + "ftyp".toByteArray() + byteArrayOf(0x7F, -1, -1, -1, -1, -1, -1, -1)
        assertFalse(FragmentedMp4.isFragmented(file(huge).absolutePath))
    }

    @Test
    fun `a stream that ignores ranges is not treated as fragmented`() {
        val bytes = fragmented()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/v") { exchange ->
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }

            start()
        }

        try {
            assertFalse(FragmentedMp4.isFragmented("http://127.0.0.1:${server.address.port}/v"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `a slow stream gives up within the time budget`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/v") { exchange ->
                Thread.sleep(10_000)
                exchange.close()
            }

            executor = java.util.concurrent.Executors.newCachedThreadPool()
            start()
        }

        try {
            val started = System.currentTimeMillis()
            val url = "http://127.0.0.1:${server.address.port}/v"

            assertArrayEquals(emptyArray<String>(), FragmentedMp4.playbackOptions(url))
            assertTrue(System.currentTimeMillis() - started < 4_500)
        } finally {
            server.stop(0)
        }
    }

    private fun fragmented() = box("ftyp", ByteArray(8)) +
        box("moov", box("mvhd", ByteArray(100)) + box("trak", ByteArray(300)) + box("mvex", ByteArray(32))) +
        box("moof", ByteArray(40)) + box("mdat", ByteArray(500))

    private fun regularFastStart() = box("ftyp", ByteArray(8)) +
        box("moov", box("mvhd", ByteArray(100)) + box("trak", ByteArray(300))) + box("mdat", ByteArray(500))

    private fun regularMoovAtEnd() = box("ftyp", ByteArray(8)) + box("mdat", ByteArray(500)) +
        box("moov", box("mvhd", ByteArray(100)))

    private fun box(type: String, body: ByteArray): ByteArray {
        val size = body.size + 8

        return ByteArrayOutputStream().apply {
            write(byteArrayOf((size ushr 24).toByte(), (size ushr 16).toByte(), (size ushr 8).toByte(), size.toByte()))
            write(type.toByteArray(Charsets.ISO_8859_1))
            write(body)
        }.toByteArray()
    }

    private fun file(bytes: ByteArray) = File.createTempFile("probe", ".mp4").apply {
        writeBytes(bytes)
        deleteOnExit()
    }
}
