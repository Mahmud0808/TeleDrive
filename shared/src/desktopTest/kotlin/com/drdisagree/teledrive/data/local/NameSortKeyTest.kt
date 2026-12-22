package com.drdisagree.teledrive.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class NameSortKeyTest {

    @Test
    fun `numbers sort by value and case does not matter`() {
        val names = listOf("file10.txt", "File2.txt", "file1.txt", "Émile.txt", "émile 2.txt", "file02b.txt")

        assertEquals(
            listOf("file1.txt", "File2.txt", "file02b.txt", "file10.txt", "Émile.txt", "émile 2.txt"),
            names.sortedBy(NameSortKey::of)
        )
    }
}
