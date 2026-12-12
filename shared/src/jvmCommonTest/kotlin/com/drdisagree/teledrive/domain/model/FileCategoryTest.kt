package com.drdisagree.teledrive.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FileCategoryTest {

    @Test
    fun `android packages are apps whatever mime telegram reports`() {
        listOf("a.apk", "a.aab", "a.apks", "a.apkm", "a.xapk", "main.1.com.game.obb").forEach {
            assertEquals(it, FileCategory.APP, FileCategory.fromMimeType("application/zip", it))
            assertEquals(it, FileCategory.APP, FileCategory.fromMimeType("application/octet-stream", it))
        }
    }

    @Test
    fun `desktop installers are apps`() {
        assertEquals(FileCategory.APP, FileCategory.fromMimeType("application/x-msdownload", "setup.exe"))
        assertEquals(FileCategory.APP, FileCategory.fromMimeType("application/octet-stream", "app.dmg"))
    }

    @Test
    fun `ebooks are books`() {
        assertEquals(FileCategory.BOOK, FileCategory.fromMimeType("application/epub+zip", "novel.epub"))
        assertEquals(FileCategory.BOOK, FileCategory.fromMimeType("image/vnd.djvu", "scan.djvu"))
    }

    @Test
    fun `office files and archives are sorted by mime or extension`() {
        assertEquals(FileCategory.DOCUMENT, FileCategory.fromMimeType("application/msword", "a.doc"))
        assertEquals(FileCategory.DOCUMENT, FileCategory.fromMimeType("application/octet-stream", "a.xlsx"))
        assertEquals(FileCategory.ARCHIVE, FileCategory.fromMimeType("application/x-xz", "a.tar.xz"))
        assertEquals(FileCategory.ARCHIVE, FileCategory.fromMimeType("application/zip", "a.zip"))
    }

    @Test
    fun `media keeps its category`() {
        assertEquals(FileCategory.IMAGE, FileCategory.fromMimeType("image/jpeg", "a.jpg"))
        assertEquals(FileCategory.VIDEO, FileCategory.fromMimeType("video/mp4", "a.mp4"))
        assertEquals(FileCategory.OTHER, FileCategory.fromMimeType("application/octet-stream", "blob"))
    }
}
