package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.media.StreamHarness.Companion.CACHE_LIMIT
import com.drdisagree.teledrive.core.media.StreamHarness.Companion.CHUNK
import com.drdisagree.teledrive.core.media.StreamHarness.Companion.VIDEO
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamStressTest {

    private val peakAllowed = CACHE_LIMIT + RangeDownload.READ_AHEAD_BYTES

    @Test
    fun `a long video plays through while its data is still arriving`() = runBlocking {
        val harness = StreamHarness(gradual = true)
        val source = harness.source()

        harness.playThrough(source)
        source.close()
        harness.awaitReleased()

        assertTrue(harness.telegram.store.peakBytes <= peakAllowed)
        assertEquals(0, harness.telegram.store.bytes)
    }

    @Test
    fun `players jumping around and reopening always read the right bytes`() = runBlocking {
        val harness = StreamHarness(gradual = true)

        List(PLAYERS) { player ->
            async(Dispatchers.IO) { jumpAround(harness, Random(player)) }
        }.awaitAll()
        harness.awaitReleased()

        assertTrue(harness.telegram.store.peakBytes <= peakAllowed)
        assertEquals(0, harness.telegram.store.bytes)
    }

    @Test
    fun `a stream is limited again once the shared download stops`() = runBlocking {
        val harness = StreamHarness()
        harness.telegram.claimFile(SparseTelegram.FILE_ID)
        val source = harness.source()
        source.read(0, CHUNK)

        harness.telegram.releaseFile(SparseTelegram.FILE_ID)
        harness.telegram.store.clear()
        source.read(0, CHUNK)
        source.read(CHUNK.toLong(), CHUNK)

        assertTrue(harness.telegram.requests.last().last < RangeDownload.READ_AHEAD_BYTES)
    }

    @Test
    fun `a stream past the limit stops once the shared download is gone`() = runBlocking {
        val harness = StreamHarness()
        harness.telegram.claimFile(SparseTelegram.FILE_ID)
        val source = harness.source()
        source.read(0, CHUNK)
        val before = harness.telegram.cancels.get()

        harness.telegram.releaseFile(SparseTelegram.FILE_ID)
        source.read(CHUNK.toLong(), CHUNK)

        assertEquals(before + 1, harness.telegram.cancels.get())
    }

    private suspend fun jumpAround(harness: StreamHarness, random: Random) = repeat(REOPENS) {
        harness.source().use { source ->
            var position = random.nextLong(VIDEO)
            repeat(READS) {
                if (random.nextInt(READS) == 0) position = random.nextLong(VIDEO)

                val bytes = source.read(position, CHUNK)
                assertArrayEquals(SparseTelegram.contentAt(position, bytes.size), bytes)
                position = (position + bytes.size) % VIDEO
            }
        }
    }

    private companion object {
        const val PLAYERS = 3
        const val REOPENS = 6
        const val READS = 25
    }
}
