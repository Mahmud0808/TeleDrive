package com.drdisagree.teledrive.core.telegram

import org.drinkless.tdlib.TdApi

private const val PREVIEW_EDGE = 512

internal fun TdApi.MessageContent.thumbnailFile(): TdApi.File? = when (this) {
    is TdApi.MessageDocument -> document.thumbnail?.file
    is TdApi.MessagePhoto -> photo.sizes.previewSize()?.photo
    is TdApi.MessageVideo -> video.thumbnail?.stillFile()
    is TdApi.MessageAnimation -> animation.thumbnail?.stillFile()
    is TdApi.MessageAudio -> audio.albumCoverThumbnail?.stillFile()
    else -> null
}

internal fun TdApi.MessageContent.miniThumbnailData(): ByteArray? = when (this) {
    is TdApi.MessageDocument -> document.minithumbnail?.data
    is TdApi.MessagePhoto -> photo.minithumbnail?.data
    is TdApi.MessageVideo -> video.minithumbnail?.data
    is TdApi.MessageAnimation -> animation.minithumbnail?.data
    is TdApi.MessageAudio -> audio.albumCoverMinithumbnail?.data
    else -> null
}

private fun Array<TdApi.PhotoSize>.previewSize(): TdApi.PhotoSize? =
    filter { maxOf(it.width, it.height) >= PREVIEW_EDGE }.minByOrNull { it.width.toLong() * it.height }
        ?: maxByOrNull { it.width.toLong() * it.height }

private fun TdApi.Thumbnail.stillFile(): TdApi.File? = file.takeIf {
    format is TdApi.ThumbnailFormatJpeg ||
        format is TdApi.ThumbnailFormatPng ||
        format is TdApi.ThumbnailFormatWebp
}
