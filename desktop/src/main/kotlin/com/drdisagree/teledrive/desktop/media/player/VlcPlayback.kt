package com.drdisagree.teledrive.desktop.media.player

import com.drdisagree.teledrive.core.common.SafeLog
import com.sun.jna.NativeLibrary
import java.io.File
import java.util.concurrent.Executors
import uk.co.caprica.vlcj.binding.support.runtime.RuntimeUtil
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.factory.discovery.NativeDiscovery
import uk.co.caprica.vlcj.player.base.MediaPlayer

/**
 * Prefers the bundled libVLC (Windows, macOS, Linux AppImage), then the distro or system VLC;
 * without either, previews keep the external player.
 */
object VlcPlayback {

    val factory: MediaPlayerFactory? by lazy {
        runCatching { createFactory() }
            .onFailure { SafeLog.w(TAG, "Inline playback unavailable: ${it.message}") }
            .getOrNull()
    }

    val available: Boolean get() = factory != null

    private val releaser = Executors.newSingleThreadExecutor { task ->
        Thread(task, "vlc-release").apply { isDaemon = true }
    }

    fun releaseInBackground(player: MediaPlayer) {
        releaser.execute {
            runCatching {
                player.controls().stop()
                player.release()
            }.onFailure { SafeLog.w(TAG, "Releasing a player failed: ${it.message}") }
        }
    }

    private fun createFactory(): MediaPlayerFactory {
        val bundle = bundled()

        return if (bundle != null) {
            bundle.plugins?.let { setPluginPath(it) }

            NativeLibrary.addSearchPath(
                RuntimeUtil.getLibVlcLibraryName(),
                bundle.libraries.absolutePath
            )
            NativeLibrary.addSearchPath(
                RuntimeUtil.getLibVlcCoreLibraryName(),
                bundle.libraries.absolutePath
            )

            // libvlc links to @rpath/libvlccore.dylib but has no rpath, so core must already be loaded
            if (RuntimeUtil.isMac()) {
                NativeLibrary.getInstance(RuntimeUtil.getLibVlcCoreLibraryName())
            }

            MediaPlayerFactory(null as NativeDiscovery?, LIBVLC_ARGS)
        } else {
            MediaPlayerFactory(NativeDiscovery(), LIBVLC_ARGS)
        }
    }

    private fun bundled(): VlcBundle? {
        appImageBundle()?.let { return it }

        val root = System.getProperty("compose.application.resources.dir")
            ?.let { File(it, "vlc") }
            ?: return null
        if (File(root, "libvlc.dll").exists()) return VlcBundle(root, null)

        val libraries = File(root, "lib")
        if (!File(libraries, "libvlc.dylib").exists()) return null
        return VlcBundle(libraries, File(root, "plugins").takeIf { it.isDirectory })
    }

    private fun appImageBundle(): VlcBundle? {
        val libraries = System.getenv("APPDIR")?.let { File(it, "usr/lib") } ?: return null
        if (!File(libraries, "libvlc.so.5").exists()) return null
        return VlcBundle(libraries, File(libraries, "vlc/plugins").takeIf { it.isDirectory })
    }

    private fun setPluginPath(plugins: File) {
        runCatching { PosixLibC.INSTANCE.setenv(PLUGIN_ENV_NAME, plugins.absolutePath, 1) }
            .onFailure { SafeLog.w(TAG, "Could not point libVLC at the bundled plugins") }
    }

    private const val STREAM_BUFFER_MS = 3_000
    private val LIBVLC_ARGS = listOf("--no-video-title-show", "--quiet", "--network-caching=$STREAM_BUFFER_MS")
    private const val PLUGIN_ENV_NAME = "VLC_PLUGIN_PATH"
    private const val TAG = "VlcPlayback"
}
