package com.drdisagree.teledrive.desktop.media.player

import java.awt.image.BufferedImage
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.embedded.videosurface.CallbackVideoSurface
import uk.co.caprica.vlcj.player.embedded.videosurface.VideoSurfaceAdapters
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormat
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormatCallbackAdapter
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.RenderCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.format.RV32BufferFormat

internal object VlcFrameGrabber {

    private val oneAtATime = Mutex()

    suspend fun grab(file: File): BufferedImage? {
        if (!VlcPlayback.available) return null

        return FRAME_SECONDS.firstNotNullOfOrNull { seconds ->
            grabAt(file.absolutePath, mediaOptions(seconds), LOCAL_TIMEOUT_SECONDS)
        }
    }

    suspend fun grabStream(url: String): BufferedImage? {
        if (!VlcPlayback.available) return null
        return grabAt(url, mediaOptions(0.0) + STREAM_OPTIONS, STREAM_TIMEOUT_SECONDS)
    }

    private suspend fun grabAt(
        mrl: String,
        options: Array<String>,
        timeoutSeconds: Long
    ): BufferedImage? = oneAtATime.withLock { playUntilFrame(mrl, options, timeoutSeconds) }

    private fun playUntilFrame(
        mrl: String,
        options: Array<String>,
        timeoutSeconds: Long
    ): BufferedImage? {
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

            if (player.media().play(mrl, *options)) {
                runCatching { result.get(timeoutSeconds, TimeUnit.SECONDS) }.getOrNull()
            } else {
                null
            }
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

    private val FRAME_SECONDS = listOf(1.0, 0.0)
    private val STREAM_OPTIONS = arrayOf(
        ":prefetch-buffer-size=16",
        ":prefetch-read-size=16384",
        ":network-caching=0"
    )
    private const val LOCAL_TIMEOUT_SECONDS = 10L
    private const val STREAM_TIMEOUT_SECONDS = 45L
    private const val MAX_FRAME_EDGE = 1024.0
}
