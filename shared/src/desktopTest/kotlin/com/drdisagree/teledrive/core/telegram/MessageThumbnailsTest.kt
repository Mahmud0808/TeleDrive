package com.drdisagree.teledrive.core.telegram

import it.tdlight.jni.TdApi
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MessageThumbnailsTest {

    @Test
    fun `a photo posted in telegram uses the smallest size that fills a tile`() {
        val content = TdApi.MessagePhoto().apply {
            photo = TdApi.Photo().apply {
                sizes = arrayOf(size(1, 90, 67), size(2, 320, 240), size(3, 800, 600), size(4, 1280, 960))
                minithumbnail = mini(byteArrayOf(1))
            }
        }

        assertEquals(3, content.thumbnailFile()?.id)
        assertArrayEquals(byteArrayOf(1), content.miniThumbnailData())
    }

    @Test
    fun `a small photo falls back to its largest size`() {
        val content = TdApi.MessagePhoto().apply {
            photo = TdApi.Photo().apply { sizes = arrayOf(size(1, 90, 67), size(2, 320, 240)) }
        }

        assertEquals(2, content.thumbnailFile()?.id)
    }

    @Test
    fun `a video uses its still thumbnail`() {
        val content = TdApi.MessageVideo().apply {
            video = TdApi.Video().apply {
                thumbnail = thumb(7, TdApi.ThumbnailFormatJpeg())
                minithumbnail = mini(byteArrayOf(2))
            }
        }

        assertEquals(7, content.thumbnailFile()?.id)
        assertArrayEquals(byteArrayOf(2), content.miniThumbnailData())
    }

    @Test
    fun `an animated thumbnail is skipped for the mini one`() {
        val content = TdApi.MessageAnimation().apply {
            animation = TdApi.Animation().apply {
                thumbnail = thumb(8, TdApi.ThumbnailFormatMpeg4())
                minithumbnail = mini(byteArrayOf(3))
            }
        }

        assertNull(content.thumbnailFile())
        assertArrayEquals(byteArrayOf(3), content.miniThumbnailData())
    }

    @Test
    fun `a document keeps its own thumbnail`() {
        val content = TdApi.MessageDocument().apply {
            document = TdApi.Document().apply { thumbnail = thumb(9, TdApi.ThumbnailFormatJpeg()) }
        }

        assertEquals(9, content.thumbnailFile()?.id)
    }

    @Test
    fun `text has no thumbnail`() {
        assertNull(TdApi.MessageText().thumbnailFile())
        assertNull(TdApi.MessageText().miniThumbnailData())
    }

    private fun file(id: Int) = TdApi.File().apply { this.id = id }

    private fun size(id: Int, width: Int, height: Int) = TdApi.PhotoSize().apply {
        photo = file(id)
        this.width = width
        this.height = height
    }

    private fun thumb(id: Int, format: TdApi.ThumbnailFormat) = TdApi.Thumbnail().apply {
        this.format = format
        file = file(id)
    }

    private fun mini(data: ByteArray) = TdApi.Minithumbnail().apply { this.data = data }
}
