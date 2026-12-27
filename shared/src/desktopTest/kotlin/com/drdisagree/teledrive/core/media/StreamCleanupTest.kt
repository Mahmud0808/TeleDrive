package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.media.StreamHarness.Companion.CHUNK
import com.drdisagree.teledrive.core.media.StreamHarness.Companion.VIDEO
import java.io.File
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamCleanupTest {

    @Test
    fun `closing the player deletes the streamed copy`() = runBlocking {
        val harness = StreamHarness()
        val source = harness.source()
        source.read(0, CHUNK)

        source.close()
        harness.awaitReleased()

        assertEquals(0, harness.telegram.store.bytes)
        assertEquals(1, harness.telegram.deletes.get())
    }

    @Test
    fun `a seek that reopens the source keeps the streamed copy`() = runBlocking {
        val harness = StreamHarness()
        val first = harness.source()
        first.read(0, CHUNK)

        first.close()
        val second = harness.source()
        second.size()
        harness.outlastLinger()

        assertEquals(0, harness.telegram.deletes.get())
        assertArrayEquals(SparseTelegram.contentAt(0, CHUNK), second.read(0, CHUNK))
    }

    @Test
    fun `the copy stays while the player is open even after everything was loaded`() = runBlocking {
        val harness = StreamHarness()
        val session = StreamSession(harness.files)
        harness.source(session).use { it.read(0, CHUNK) }
        harness.source(session).use { it.read(0, CHUNK) }

        harness.outlastLinger()
        assertEquals(0, harness.telegram.deletes.get())

        session.close()
        harness.awaitReleased()
        assertEquals(1, harness.telegram.deletes.get())
    }

    @Test
    fun `a source outliving its player still cleans up`() = runBlocking {
        val harness = StreamHarness()
        val session = StreamSession(harness.files)
        session.close()

        harness.source(session).use { it.read(0, CHUNK) }
        harness.awaitReleased()

        assertEquals(1, harness.telegram.deletes.get())
    }

    @Test
    fun `one of two players closing keeps the copy for the other`() = runBlocking {
        val harness = StreamHarness()
        val first = harness.source()
        val second = harness.source()
        first.read(0, CHUNK)
        second.read(0, CHUNK)

        first.close()
        harness.outlastLinger()
        assertEquals(0, harness.telegram.deletes.get())

        second.close()
        harness.awaitReleased()
        assertEquals(1, harness.telegram.deletes.get())
    }

    @Test
    fun `a file already on the device is neither downloaded nor deleted`() = runBlocking {
        val local = File.createTempFile("streamed", ".bin").apply { deleteOnExit() }
        val harness = StreamHarness(localPath = local.absolutePath)
        val source = harness.source()

        harness.playThrough(source)
        source.close()
        harness.awaitReleased()

        assertTrue(harness.telegram.requests.isEmpty())
        assertEquals(0, harness.telegram.deletes.get())
    }

    @Test
    fun `a stream left unread gives up its copy and still resumes`() = runBlocking {
        val harness = StreamHarness(idle = 50.milliseconds)
        val source = harness.source()
        source.read(0, CHUNK)

        harness.outlastLinger()
        assertEquals(0, harness.telegram.store.bytes)

        assertArrayEquals(
            SparseTelegram.contentAt(CHUNK.toLong(), CHUNK),
            source.read(CHUNK.toLong(), CHUNK)
        )
    }

    @Test
    fun `a queued download keeps what was streamed`() = runBlocking {
        val harness = StreamHarness(unfinishedDownload = true)
        val source = harness.source()

        harness.playThrough(source)
        source.close()
        harness.awaitReleased()

        assertEquals(0, harness.telegram.deletes.get())
    }

    @Test
    fun `a running download is not limited cancelled or deleted`() = runBlocking {
        val harness = StreamHarness()
        harness.telegram.claimFile(SparseTelegram.FILE_ID)
        val source = harness.source()
        source.read(0, CHUNK)

        source.close()
        harness.awaitReleased(claims = 1)

        assertEquals(listOf(0 until VIDEO), harness.telegram.requests.toList())
        assertEquals(0, harness.telegram.cancels.get())
        assertEquals(0, harness.telegram.deletes.get())
    }

    @Test
    fun `a closed source cannot start a new stream`() = runBlocking {
        val harness = StreamHarness()
        val source = harness.source()
        source.read(0, CHUNK)
        source.close()

        assertThrows(IOException::class.java) { runBlocking { source.size() } }
        harness.awaitReleased()
    }
}
