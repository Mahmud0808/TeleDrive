package com.drdisagree.teledrive.core.media

import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalStreamServerTest {

    private val server = LocalStreamServer()
    private val bytes = Random(7).nextBytes(700_000)
    private var closed = false

    private val source = object : MediaByteSource {
        override suspend fun size(): Long = bytes.size.toLong()

        override suspend fun read(position: Long, count: Int): ByteArray {
            val end = minOf(bytes.size.toLong(), position + count).toInt()
            return bytes.copyOfRange(position.toInt(), end)
        }

        override fun close() {
            closed = true
        }
    }

    @After
    fun tearDown() = server.stopAll()

    @Test
    fun `a plain request returns the whole file`() {
        val url = server.serve("clip one.mp4", "video/mp4", source)
        val connection = open(url)

        assertEquals(200, connection.responseCode)
        assertEquals("video/mp4", connection.contentType)
        assertArrayEquals(bytes, connection.inputStream.use { it.readBytes() })
    }

    @Test
    fun `a range request returns just that slice`() {
        val connection = open(server.serve("clip.mp4", "video/mp4", source)).apply {
            setRequestProperty("Range", "bytes=1000-299999")
        }

        assertEquals(206, connection.responseCode)
        assertEquals("bytes 1000-299999/700000", connection.getHeaderField("Content-Range"))
        assertArrayEquals(
            bytes.copyOfRange(1000, 300_000),
            connection.inputStream.use { it.readBytes() }
        )
    }

    @Test
    fun `a suffix range returns the end of the file`() {
        val connection = open(server.serve("clip.mp4", "video/mp4", source)).apply {
            setRequestProperty("Range", "bytes=-500")
        }

        assertEquals(206, connection.responseCode)
        assertArrayEquals(
            bytes.copyOfRange(bytes.size - 500, bytes.size),
            connection.inputStream.use { it.readBytes() }
        )
    }

    @Test
    fun `a guessed address without the token is refused`() {
        val url = server.serve("clip.mp4", "video/mp4", source)
        val guessed = url.substringBeforeLast("/").substringBeforeLast("/") + "/abc/clip.mp4"

        assertEquals(404, open(guessed).responseCode)
    }

    @Test
    fun `stopping closes the stream and its source`() {
        val url = server.serve("clip.mp4", "video/mp4", source)
        server.stopAll()

        assertTrue(closed)
        assertTrue(runCatching { open(url).responseCode }.isFailure)
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 5_000
        readTimeout = 5_000
    }
}
