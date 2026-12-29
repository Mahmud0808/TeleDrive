package com.drdisagree.teledrive.core.files

import org.junit.Assert.assertEquals
import org.junit.Test

class DotNamesTest {

    @Test
    fun `sanitize replaces names made only of dots`() {
        assertEquals("_", FileNameUtils.sanitize("."))
        assertEquals("__", FileNameUtils.sanitize(".."))
        assertEquals("__", FileNameUtils.sanitize(" .. "))
        assertEquals("____", FileNameUtils.sanitize(".. ."))
    }

    @Test
    fun `sanitize keeps dots that belong to a name`() {
        assertEquals(".gitignore", FileNameUtils.sanitize(".gitignore"))
        assertEquals("..notes", FileNameUtils.sanitize("..notes"))
        assertEquals("a..b.txt", FileNameUtils.sanitize("a..b.txt"))
    }

    @Test
    fun `sanitize path cleans every segment and drops empty ones`() {
        assertEquals("Trips/2024", FileNameUtils.sanitizePath("/Trips//2024/"))
        assertEquals("__/a/_", FileNameUtils.sanitizePath("../a/."))
        assertEquals(".._up", FileNameUtils.sanitizePath("""..\up"""))
        assertEquals("", FileNameUtils.sanitizePath(""))
    }
}
