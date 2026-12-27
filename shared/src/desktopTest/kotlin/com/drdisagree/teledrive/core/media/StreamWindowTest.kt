package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.media.StreamHarness.Companion.CACHE_LIMIT
import com.drdisagree.teledrive.core.media.StreamHarness.Companion.CHUNK
import com.drdisagree.teledrive.core.media.StreamHarness.Companion.MB
import com.drdisagree.teledrive.core.media.StreamHarness.Companion.VIDEO
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamWindowTest {

    @Test
    fun `a long video plays through without passing the cache limit`() = runBlocking {
        val harness = StreamHarness()

        harness.playThrough(harness.source())

        assertTrue(harness.telegram.requests.all { it.last - it.first < RangeDownload.READ_AHEAD_BYTES * 2 })
        assertTrue(harness.telegram.deletes.get() > 0)
        assertTrue(harness.telegram.store.peakBytes <= CACHE_LIMIT + RangeDownload.READ_AHEAD_BYTES)
    }

    @Test
    fun `a split video plays through without passing the cache limit`() = runBlocking {
        val harness = StreamHarness()
        val parts = listOf(MediaPart("remote", 0, VIDEO))
        val source = PartedMediaByteSource(
            telegramClient = harness.telegram,
            streamCrypto = StreamCrypto(),
            parts = parts,
            encrypted = false,
            contentKey = null,
            streamedFiles = harness.files
        )

        harness.playThrough(source)
        source.close()
        harness.awaitReleased()

        assertTrue(harness.telegram.store.peakBytes <= CACHE_LIMIT + RangeDownload.READ_AHEAD_BYTES)
        assertEquals(0, harness.telegram.store.bytes)
    }

    @Test
    fun `a nearly full device keeps at most two windows`() = runBlocking {
        val harness = StreamHarness(freeBytes = NEARLY_FULL)

        harness.playThrough(harness.source())

        assertTrue(harness.telegram.store.peakBytes <= RangeDownload.READ_AHEAD_BYTES * 2)
    }

    @Test
    fun `a full device stops the stream before anything is written`() {
        val harness = StreamHarness(freeBytes = FULL)
        val source = harness.source()

        assertThrows(IOException::class.java) { runBlocking { source.read(0, CHUNK) } }
        assertTrue(harness.telegram.requests.isEmpty())
    }

    @Test
    fun `an unknown disk size does not block streaming`() = runBlocking {
        val harness = StreamHarness(freeBytes = 0, diskBytes = 0)

        assertEquals(CHUNK, harness.source().read(0, CHUNK).size)
    }

    @Test
    fun `jumping ahead downloads only around the new position`() = runBlocking {
        val harness = StreamHarness()
        val source = harness.source()
        source.read(0, CHUNK)

        val bytes = source.read(FAR_AHEAD, CHUNK)

        assertArrayEquals(SparseTelegram.contentAt(FAR_AHEAD, CHUNK), bytes)
        assertEquals(FAR_AHEAD, harness.telegram.requests.last().first)
        assertEquals(ReadHead.START_WINDOW_BYTES * 2, harness.telegram.store.bytes)
    }

    private companion object {
        const val NEARLY_FULL = 120 * MB
        const val FULL = 20 * MB
        const val FAR_AHEAD = 400 * MB
    }
}
