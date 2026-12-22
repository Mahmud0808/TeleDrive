package com.drdisagree.teledrive.desktop.transfer

import java.io.IOException
import java.nio.file.ClosedWatchServiceException
import java.nio.file.FileSystems
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardWatchEventKinds
import java.nio.file.WatchKey
import java.nio.file.WatchService
import java.nio.file.attribute.BasicFileAttributes
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class DesktopFolderWatcher {

    fun changes(folders: Set<String>): Flow<Unit> = callbackFlow {
        val service = FileSystems.getDefault().newWatchService()
        val keys = ConcurrentHashMap<WatchKey, Path>()

        folders.mapNotNull { runCatching { Paths.get(it) }.getOrNull() }
            .filter { Files.isDirectory(it) }
            .forEach { registerTree(service, keys, it) }

        val worker = thread(isDaemon = true, name = THREAD_NAME) {
            try {
                while (true) {
                    val key = service.take()
                    val directory = keys[key]

                    for (event in key.pollEvents()) {
                        val child = (event.context() as? Path)?.let { directory?.resolve(it) }
                        if (event.kind() == StandardWatchEventKinds.ENTRY_CREATE &&
                            child != null && Files.isDirectory(child)
                        ) {
                            registerTree(service, keys, child)
                        }

                        trySend(Unit)
                    }

                    if (!key.reset()) keys.remove(key)
                }
            } catch (_: ClosedWatchServiceException) {
            } catch (_: InterruptedException) {
            }
        }

        awaitClose {
            runCatching { service.close() }
            worker.interrupt()
        }
    }

    private fun registerTree(service: WatchService, keys: MutableMap<WatchKey, Path>, root: Path) {
        runCatching {
            Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
                override fun preVisitDirectory(
                    dir: Path,
                    attrs: BasicFileAttributes
                ): FileVisitResult {
                    if (dir != root && dir.fileName?.toString()?.startsWith('.') == true) {
                        return FileVisitResult.SKIP_SUBTREE
                    }

                    runCatching {
                        val key = dir.register(
                            service,
                            StandardWatchEventKinds.ENTRY_CREATE,
                            StandardWatchEventKinds.ENTRY_MODIFY
                        )
                        keys[key] = dir
                    }

                    return FileVisitResult.CONTINUE
                }

                override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult =
                    FileVisitResult.CONTINUE
            })
        }
    }

    private companion object {
        const val THREAD_NAME = "backup-folder-watcher"
    }
}
