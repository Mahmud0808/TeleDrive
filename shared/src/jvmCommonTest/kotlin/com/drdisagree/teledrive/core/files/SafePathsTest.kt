package com.drdisagree.teledrive.core.files

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class SafePathsTest {

    private val root = File("cache/previews").absoluteFile

    @Test
    fun `ordinary names are left alone`() {
        assertEquals(File(root, "0f8b-AQAD-photo.jpg"), SafePaths.child(root, "0f8b-AQAD-photo.jpg"))
    }

    @Test
    fun `a name cannot leave its directory`() {
        val names = listOf(
            "..",
            ".",
            "../../startup/x-run.bat",
            """..\..\startup\x-run.bat""",
            "/etc/x",
            """C:\x"""
        )

        names.forEach { name ->
            assertEquals(name, root, SafePaths.child(root, name).canonicalFile.parentFile)
        }
    }

    @Test
    fun `folders keep their tree`() {
        assertEquals(File(root, "Trips/2024"), SafePaths.folder(root, "Trips/2024"))
    }

    @Test
    fun `no folder means the root`() {
        listOf(null, "", " ", "/").forEach { path ->
            assertEquals(root, SafePaths.folder(root, path))
        }
    }

    @Test
    fun `a folder path cannot climb out`() {
        assertEquals(File(root, "__/__/victim"), SafePaths.folder(root, "../../victim"))
        assertEquals(File(root, "a/__/__/b"), SafePaths.folder(root, "a/../../b"))
    }
}
