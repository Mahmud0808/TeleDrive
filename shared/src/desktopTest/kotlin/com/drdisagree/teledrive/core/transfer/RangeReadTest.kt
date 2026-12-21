package com.drdisagree.teledrive.core.transfer

import java.io.EOFException
import java.io.File
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class RangeReadTest {

    private val source = File.createTempFile("range", ".bin").apply { writeBytes(ByteArray(100) { it.toByte() }) }

    @After
    fun tearDown() {
        source.delete()
    }

    @Test
    fun `a range inside the file reads exactly its bytes`() {
        var bytes = ByteArray(0)
        source.readRange(90, 10) { bytes = it.readBytes() }
        assertArrayEquals(ByteArray(10) { (90 + it).toByte() }, bytes)
    }

    @Test(expected = EOFException::class)
    fun `a file that ends inside the range is rejected`() {
        source.readRange(80, 30) { it.readBytes() }
    }

    @Test(expected = EOFException::class)
    fun `a range that starts past the end is rejected`() {
        source.readRange(150, 10) { it.readBytes() }
    }
}
