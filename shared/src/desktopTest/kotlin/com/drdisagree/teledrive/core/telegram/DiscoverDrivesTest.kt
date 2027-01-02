package com.drdisagree.teledrive.core.telegram

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class DiscoverDrivesTest {

    private val named = StorageChannel(chatId = 1, title = "TeleDrive", documentCount = 0)
    private val renamed = StorageChannel(chatId = 2, title = "Photos", documentCount = 0)
    private val searches = mutableListOf<Boolean>()

    @Test
    fun `setup stops at the drives found by name`() {
        assertEquals(listOf(named), discover(namedFirst = true, listOf(named, renamed)))
        assertEquals(listOf(true), searches)
    }

    @Test
    fun `setup reads every channel when no drive has the name`() {
        assertEquals(listOf(renamed), discover(namedFirst = true, listOf(renamed)))
        assertEquals(listOf(true, false), searches)
    }

    @Test
    fun `setup does not read every channel when a known drive has the name`() {
        assertEquals(emptyList<Any>(), discover(namedFirst = true, listOf(renamed), hasNamedDrive = true))
        assertEquals(listOf(true), searches)
    }

    @Test
    fun `a full search also finds renamed drives`() {
        val found = discover(namedFirst = false, listOf(named, renamed), hasNamedDrive = true)

        assertEquals(listOf(named, renamed), found)
        assertEquals(listOf(false), searches)
    }

    private fun discover(
        namedFirst: Boolean,
        drives: List<StorageChannel>,
        hasNamedDrive: Boolean = false
    ) = runBlocking {
        discoverDrives(namedFirst, hasNamedDrive) { namedOnly ->
            searches += namedOnly
            drives.filter { !namedOnly || it == named }
        }
    }
}
