package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.media.MediaByteSource
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaStreamServerTest {

    private val server = MediaStreamServer()
    private val bytes = Random(7).nextBytes(700_000)
    private val closed = CountDownLatch(1)

    private fun source() = object : MediaByteSource {
        override suspend fun size(): Long = bytes.size.toLong()

        override suspend fun read(position: Long, count: Int): ByteArray {
            val end = minOf(bytes.size.toLong(), position + count).toInt()
            return bytes.copyOfRange(position.toInt(), end)
        }

        override fun close() {
            closed.countDown()
        }
    }

    @After
    fun tearDown() = server.stop()

    @Test
    fun `a plain request with the token returns the whole file`() {
        val url = server.serve("clip one.mp4", "video/mp4") { source() }
        val connection = open(url)

        assertEquals(200, connection.responseCode)
        assertEquals("video/mp4", connection.contentType)
        assertArrayEquals(bytes, connection.inputStream.use { it.readBytes() })
    }

    @Test
    fun `a range request with the token returns just that slice`() {
        val connection = open(server.serve("clip.mp4", "video/mp4") { source() }).apply {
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
    fun `a request without the token is refused`() {
        val url = server.serve("clip.mp4", "video/mp4") { source() }
        val guessed = url.substringBeforeLast("/").substringBeforeLast("/") + "/clip.mp4"

        assertEquals(404, open(guessed).responseCode)
    }

    @Test
    fun `a request with a wrong token is refused`() {
        val url = server.serve("clip.mp4", "video/mp4") { source() }
        val guessed = url.substringBeforeLast("/").substringBeforeLast("/") +
            "/00000000000000000000000000000000/clip.mp4"

        assertEquals(404, open(guessed).responseCode)
    }

    @Test
    fun `replacing the stream rejects the old token`() {
        val first = server.serve("clip.mp4", "video/mp4") { source() }
        val second = server.serve("clip.mp4", "video/mp4") { source() }

        assertEquals(404, open(first).responseCode)
        assertEquals(200, open(second).responseCode)
    }

    @Test
    fun `stopping closes the stream and its source`() {
        val url = server.serve("clip.mp4", "video/mp4") { source() }
        server.stop()

        assertTrue(closed.await(5, TimeUnit.SECONDS))
        assertTrue(runCatching { open(url).responseCode }.isFailure)
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 5_000
        readTimeout = 5_000
    }
}
