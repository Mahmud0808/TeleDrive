package com.drdisagree.teledrive.core.files

import com.drdisagree.teledrive.data.repository.FakeStoragePaths
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteStoreTest {

    private val storagePaths = FakeStoragePaths()
    private val store = NoteStore(storagePaths)

    @After
    fun tearDown() {
        storagePaths.cacheDir.deleteRecursively()
        storagePaths.filesDir.deleteRecursively()
    }

    @Test
    fun `titles that fit keep their names`() {
        assertEquals("Groceries.md", store.fileName("Groceries"))
        assertEquals("বাজারের তালিকা.md", store.fileName(" বাজারের তালিকা "))
        assertEquals("a_b_.md", store.fileName("a/b?"))
        assertEquals("Note.md", store.fileName("   "))

        val longest = "a".repeat(MAX_BYTES - ".md".length)
        assertEquals("$longest.md", store.fileName(longest))
    }

    @Test
    fun `a title ending in the extension does not get a second one`() {
        assertEquals("todo.md", store.fileName("todo.md"))
        assertEquals("todo.MD", store.fileName("todo.MD"))
        assertSaved("a".repeat(LONG_TITLE) + ".md")
    }

    @Test
    fun `a long Bangla title is saved`() = assertSaved(BANGLA_TITLE)

    @Test
    fun `a long English title is saved`() = assertSaved("a".repeat(MAX_BYTES))

    @Test
    fun `a long emoji title is saved without splitting an emoji`() {
        val emoji = String(Character.toChars(0x1F600))
        val title = emoji.repeat(LONG_TITLE)

        assertSaved(title)
        assertEquals("", store.fileName(title).substringBefore('-').replace(emoji, ""))
    }

    @Test
    fun `renaming a note to a long title moves it`() {
        val original = store.write(store.fileName("todo"), "old", null)

        val name = store.fileName(BANGLA_TITLE)
        val renamed = store.write(name, "new", original.absolutePath)

        assertEquals(name, renamed.name)
        assertEquals("new", store.read(renamed.absolutePath))
        assertFalse(original.exists())
        assertEquals("saving again keeps the name", name, store.fileName(name.removeSuffix(".md")))
    }

    @Test
    fun `long titles that differ only at the end stay separate notes`() {
        val first = store.write(store.fileName("$BANGLA_TITLE এক"), "first", null)
        val second = store.write(store.fileName("$BANGLA_TITLE দুই"), "second", null)

        assertEquals("first", store.read(first.absolutePath))
        assertEquals("second", store.read(second.absolutePath))
    }

    private fun assertSaved(title: String) {
        val name = store.fileName(title)
        assertTrue(name, name.endsWith(".md"))
        assertFalse(name, name.endsWith(".md.md"))
        // Windows and macOS may count the limit differently, so the byte length is checked as well.
        assertTrue(name, name.encodeToByteArray().size <= MAX_BYTES)

        val file = store.write(name, "body", null)

        assertEquals(listOf(name), file.parentFile.list()?.toList())
        assertEquals("body", store.read(file.absolutePath))
    }

    private companion object {
        const val MAX_BYTES = 255
        const val LONG_TITLE = 300

        // 120 characters, 322 bytes.
        const val BANGLA_TITLE = "আমার সোনার বাংলা আমি তোমায় ভালোবাসি আমার সোনার বাংলা আমি তোমায় ভালোবাসি " +
            "আমার সোনার বাংলা আমি তোমায় ভালোবাসি আমার সোনা"
    }
}
