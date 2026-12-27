package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.media.StreamHarness.Companion.CHUNK
import com.drdisagree.teledrive.core.media.StreamHarness.Companion.MB
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAheadTest {

    @Test
    fun `a jump starts with a small window that grows while reading on`() = runBlocking {
        val harness = StreamHarness()
        val source = harness.source()

        readOn(source, FAR, LONG)

        val fresh = harness.telegram.requests.filter { it.first >= FAR }
        assertEquals(ReadHead.START_WINDOW_BYTES, fresh.first().last - fresh.first().first + 1)
        assertTrue(fresh.any { it.last - it.first + 1 >= RangeDownload.READ_AHEAD_BYTES })
    }

    @Test
    fun `reading two distant places in turn does not restart the download on every hop`() = runBlocking {
        val harness = StreamHarness()
        val source = harness.source()

        repeat(HOPS) { hop ->
            val step = hop.toLong() * CHUNK
            assertChunk(source, step)
            assertChunk(source, FAR + step)
        }

        assertTrue(harness.telegram.requests.size <= HOPS / HOPS_PER_REQUEST)
    }

    @Test
    fun `reading ahead leaves a running download for another place alone`() = runBlocking {
        val harness = StreamHarness(gradual = true)
        val source = harness.source()
        readOn(source, 0, 2 * MB)
        assertChunk(source, FAR)

        val before = harness.telegram.requests.size
        source.read(0, CHUNK)

        assertEquals(before, harness.telegram.requests.size)
    }

    @Test
    fun `reading back over stored data downloads nothing`() = runBlocking {
        val harness = StreamHarness()
        val source = harness.source()
        readOn(source, 0, LONG)

        val before = harness.telegram.requests.size
        readOn(source, 0, LONG / 2)

        assertEquals(before, harness.telegram.requests.size)
    }

    private suspend fun readOn(source: MediaByteSource, from: Long, length: Long) {
        var position = from
        while (position < from + length) {
            assertChunk(source, position)
            position += CHUNK
        }
    }

    private suspend fun assertChunk(source: MediaByteSource, position: Long) =
        assertArrayEquals(SparseTelegram.contentAt(position, CHUNK), source.read(position, CHUNK))

    private companion object {
        const val FAR = 300 * MB
        const val LONG = 100 * MB
        const val HOPS = 120
        const val HOPS_PER_REQUEST = 4
    }
}
