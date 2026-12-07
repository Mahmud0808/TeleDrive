package com.drdisagree.teledrive.desktop.media.player

import java.awt.image.BufferedImage
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.embedded.videosurface.CallbackVideoSurface
import uk.co.caprica.vlcj.player.embedded.videosurface.VideoSurfaceAdapters
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormat
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormatCallbackAdapter
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.RenderCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.format.RV32BufferFormat

/**
 * Grabs one still from a video through libVLC, rendering off screen; null when VLC is missing
 * or no frame arrives in time.
 */
internal object VlcFrameGrabber {

    fun grab(file: File): BufferedImage? {
        if (!VlcPlayback.available) return null
        for (seconds in FRAME_SECONDS) {
            grabAt(file.absolutePath, mediaOptions(seconds), LOCAL_TIMEOUT_SECONDS)
                ?.let { return it }
        }
        return null
    }

    /**
     * Grabs the first frame from a stream URL. Seeking in would read through that much of the
     * video, which for high-bitrate camera footage is many megabytes a second, and VLC's default
     * read-ahead would pull megabytes more.
     */
    fun grabStream(url: String): BufferedImage? {
        if (!VlcPlayback.available) return null
        return grabAt(url, mediaOptions(0.0) + STREAM_OPTIONS, STREAM_TIMEOUT_SECONDS)
    }

    private fun grabAt(mrl: String, options: Array<String>, timeoutSeconds: Long): BufferedImage? {
        val factory = VlcPlayback.factory ?: return null
        val result = CompletableFuture<BufferedImage?>()
        val player = factory.mediaPlayers().newEmbeddedMediaPlayer()
        return try {
            player.videoSurface().set(frameSurface(player, result))
            player.events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
                override fun finished(mediaPlayer: MediaPlayer) {
                    result.complete(null)
                }

                override fun error(mediaPlayer: MediaPlayer) {
                    result.complete(null)
                }
            })
            if (!player.media().play(mrl, *options)) return null
            runCatching { result.get(timeoutSeconds, TimeUnit.SECONDS) }.getOrNull()
        } finally {
            runCatching { player.controls().stop() }
            runCatching { player.release() }
        }
    }

    private fun mediaOptions(seconds: Double): Array<String> = arrayOf(
        ":no-audio",
        ":no-sub-autodetect-file",
        ":start-time=$seconds"
    )

    private fun frameSurface(
        player: MediaPlayer,
        result: CompletableFuture<BufferedImage?>
    ): CallbackVideoSurface {
        var width = 0
        var height = 0

        val bufferFormat = object : BufferFormatCallbackAdapter() {
            override fun getBufferFormat(sourceWidth: Int, sourceHeight: Int): BufferFormat {
                val (frameWidth, frameHeight) = frameSize(player, sourceWidth, sourceHeight)
                width = frameWidth
                height = frameHeight
                return RV32BufferFormat(frameWidth, frameHeight)
            }
        }

        val render = object : RenderCallback {
            override fun lock(mediaPlayer: MediaPlayer) = Unit

            override fun unlock(mediaPlayer: MediaPlayer) = Unit

            override fun display(
                mediaPlayer: MediaPlayer,
                nativeBuffers: Array<ByteBuffer>,
                bufferFormat: BufferFormat,
                displayWidth: Int,
                displayHeight: Int
            ) {
                if (result.isDone || width == 0 || height == 0) return
                result.complete(toImage(nativeBuffers[0], width, height))
            }
        }

        return CallbackVideoSurface(
            bufferFormat,
            render,
            true,
            VideoSurfaceAdapters.getVideoSurfaceAdapter()
        )
    }

    /**
     * libVLC on Linux corrects the size it offers for the monitor's pixel shape, stretching the
     * frame; the track's own size and sample aspect give the true shape, and VLC scales into
     * whatever buffer is asked for. The offered size still says whether rotation applies.
     */
    private fun frameSize(player: MediaPlayer, offeredWidth: Int, offeredHeight: Int): Pair<Int, Int> {
        val track = runCatching { player.media().info().videoTracks().firstOrNull() }.getOrNull()
        var width = offeredWidth.toDouble()
        var height = offeredHeight.toDouble()
        if (track != null && track.width() > 0 && track.height() > 0) {
            val sampleAspect = if (track.sampleAspectRatio() > 0 && track.sampleAspectRatioBase() > 0) {
                track.sampleAspectRatio().toDouble() / track.sampleAspectRatioBase()
            } else 1.0
            width = track.width() * sampleAspect
            height = track.height().toDouble()
            if ((offeredWidth < offeredHeight) != (width < height)) {
                width = height.also { height = width }
            }
        }
        val scale = minOf(1.0, MAX_FRAME_EDGE / maxOf(width, height))
        return (width * scale).toInt().coerceAtLeast(1) to (height * scale).toInt().coerceAtLeast(1)
    }

    /** RV32 lays each pixel out as B, G, R, A. */
    private fun toImage(buffer: ByteBuffer, width: Int, height: Int): BufferedImage? {
        val bytes = ByteArray(width * height * 4)
        buffer.rewind()
        if (buffer.remaining() < bytes.size) return null
        buffer.get(bytes)
        val pixels = IntArray(width * height) { index ->
            val offset = index * 4
            val blue = bytes[offset].toInt() and 0xFF
            val green = bytes[offset + 1].toInt() and 0xFF
            val red = bytes[offset + 2].toInt() and 0xFF
            (red shl 16) or (green shl 8) or blue
        }
        return BufferedImage(width, height, BufferedImage.TYPE_INT_RGB).apply {
            setRGB(0, 0, width, height, pixels, 0, width)
        }
    }

    /** One second in skips black lead-ins; the start covers clips shorter than that. */
    private val FRAME_SECONDS = doubleArrayOf(1.0, 0.0)
    /**
     * VLC's read-ahead (buffer in KiB, read size in bytes) and buffering (milliseconds) cut to what
     * one frame needs; the defaults read several megabytes past it.
     */
    private val STREAM_OPTIONS = arrayOf(
        ":prefetch-buffer-size=16",
        ":prefetch-read-size=16384",
        ":network-caching=0"
    )
    private const val LOCAL_TIMEOUT_SECONDS = 10L
    private const val STREAM_TIMEOUT_SECONDS = 45L
    private const val MAX_FRAME_EDGE = 1024.0
}
