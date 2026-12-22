package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.common.SafeLog
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock

class LocalStreamServer {

    private var server: ServerSocket? = null
    private val streams = ConcurrentHashMap<String, LocalStream>()
    private val order = ArrayDeque<String>()
    private val pool = Executors.newCachedThreadPool { task ->
        Thread(task, "local-stream").apply { isDaemon = true }
    }
    private val openConnections = AtomicInteger(0)

    @Volatile
    var lastActivityAt: Long = 0L
        private set

    val isServing: Boolean get() = streams.isNotEmpty()

    val isBusy: Boolean get() = openConnections.get() > 0

    @Synchronized
    fun serve(fileName: String, mimeType: String, source: MediaByteSource): String {
        val socket = server ?: ServerSocket(0, BACKLOG, InetAddress.getByName(LOOPBACK)).also {
            server = it
            pool.execute { accept(it) }
        }
        val token = UUID.randomUUID().toString().replace("-", "")
        streams[token] = LocalStream(source, mimeType.ifBlank { FALLBACK_MIME })
        order.addLast(token)
        while (order.size > MAX_STREAMS) order.removeFirst().let { streams.remove(it)?.close() }
        lastActivityAt = System.currentTimeMillis()
        val name = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()).replace("+", "%20")
        return "http://$LOOPBACK:${socket.localPort}/$token/$name"
    }

    @Synchronized
    fun stopAll() {
        streams.values.forEach { it.close() }
        streams.clear()
        order.clear()
        runCatching { server?.close() }
        server = null
    }

    private fun accept(socket: ServerSocket) {
        while (!socket.isClosed) {
            val client = runCatching { socket.accept() }.getOrNull() ?: break
            pool.execute { handle(client) }
        }
    }

    private fun handle(client: Socket) {
        openConnections.incrementAndGet()
        try {
            client.use { socket ->
                socket.soTimeout = READ_TIMEOUT_MS
                val input = BufferedInputStream(socket.getInputStream())
                val output = BufferedOutputStream(socket.getOutputStream())
                val request = readRequest(input) ?: return
                respond(request, output)
            }
        } catch (e: Exception) {
            SafeLog.d(TAG, "stream connection ended: ${e::class.simpleName} ${e.message}")
        } finally {
            openConnections.decrementAndGet()
            lastActivityAt = System.currentTimeMillis()
        }
    }

    private fun respond(request: StreamRequest, output: OutputStream) {
        val token = request.path.trimStart('/').substringBefore('/')
        val stream = streams[URLDecoder.decode(token, StandardCharsets.UTF_8.name())]
        if (stream == null || (request.method != "GET" && request.method != "HEAD")) {
            writeHead(output, "404 Not Found", listOf("Content-Length" to "0"))
            return
        }
        val size = stream.locked { size() }
        val range = parseRange(request.range, size)
        if (request.range != null && range == null) {
            writeHead(
                output,
                "416 Range Not Satisfiable",
                listOf("Content-Range" to "bytes */$size", "Content-Length" to "0")
            )
            return
        }
        val start = range?.first ?: 0L
        val end = range?.last ?: (size - 1)
        val headers = buildList {
            add("Content-Type" to stream.mimeType)
            add("Accept-Ranges" to "bytes")
            add("Content-Length" to (end - start + 1).coerceAtLeast(0).toString())
            if (range != null) add("Content-Range" to "bytes $start-$end/$size")
        }
        writeHead(output, if (range != null) "206 Partial Content" else "200 OK", headers)
        if (request.method == "HEAD") return

        var position = start
        var emptyReads = 0
        while (position <= end && !stream.closed) {
            val count = minOf(CHUNK.toLong(), end - position + 1).toInt()
            val data = stream.locked { read(position, count) }
            if (data.isEmpty()) {
                if (stream.closed) break
                if (emptyReads >= MAX_EMPTY_READ_RETRIES) {
                    throw IOException("Media source ended before byte $end (stopped at $position)")
                }
                emptyReads++
                Thread.sleep(EMPTY_READ_RETRY_DELAY_MS)
                continue
            }
            if (data.size > count) {
                throw IOException("Media source returned ${data.size} bytes for a $count-byte read")
            }
            emptyReads = 0
            output.write(data)
            position += data.size
            lastActivityAt = System.currentTimeMillis()
        }
        output.flush()
    }

    private fun writeHead(output: OutputStream, status: String, headers: List<Pair<String, String>>) {
        val head = buildString {
            append("HTTP/1.1 ").append(status).append("\r\n")
            headers.forEach { (name, value) -> append(name).append(": ").append(value).append("\r\n") }
            append("Connection: close\r\n\r\n")
        }
        output.write(head.toByteArray(StandardCharsets.US_ASCII))
        output.flush()
    }

    private fun readRequest(input: InputStream): StreamRequest? {
        val requestLine = readLine(input) ?: return null
        val parts = requestLine.split(" ")
        if (parts.size < 2) return null
        var range: String? = null
        while (true) {
            val line = readLine(input) ?: break
            if (line.isEmpty()) break
            val colon = line.indexOf(':')
            if (colon > 0 && line.substring(0, colon).trim().equals("Range", ignoreCase = true)) {
                range = line.substring(colon + 1).trim()
            }
        }
        return StreamRequest(parts[0].uppercase(), parts[1], range)
    }

    private fun readLine(input: InputStream): String? {
        val bytes = java.io.ByteArrayOutputStream()
        while (true) {
            val next = input.read()
            if (next == -1) return if (bytes.size() == 0) null else bytes.toString("US-ASCII")
            if (next == '\n'.code) return bytes.toString("US-ASCII").trimEnd('\r')
            if (bytes.size() > MAX_LINE) return null
            bytes.write(next)
        }
    }

    private fun parseRange(header: String?, size: Long): LongRange? {
        val spec = header?.trim()?.takeIf { it.startsWith(RANGE_PREFIX) }
            ?.removePrefix(RANGE_PREFIX)
            ?.substringBefore(',')
            ?.trim()
            ?: return null
        val dash = spec.indexOf('-')
        if (dash < 0 || size <= 0) return null
        val startText = spec.take(dash)
        val endText = spec.substring(dash + 1)
        if (startText.isEmpty()) {
            val suffix = endText.toLongOrNull() ?: return null
            return (size - suffix).coerceAtLeast(0)..(size - 1)
        }
        val start = startText.toLongOrNull() ?: return null
        val end = endText.toLongOrNull()?.coerceAtMost(size - 1) ?: (size - 1)
        return if (start > end) null else start..end
    }

    private fun <T> LocalStream.locked(block: suspend MediaByteSource.() -> T): T =
        runBlocking { lock.withLock { source.block() } }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
        const val BACKLOG = 16
        const val CHUNK = 256 * 1024
        const val MAX_STREAMS = 3
        const val MAX_LINE = 8 * 1024
        const val READ_TIMEOUT_MS = 60_000
        const val MAX_EMPTY_READ_RETRIES = 3
        const val EMPTY_READ_RETRY_DELAY_MS = 150L
        const val RANGE_PREFIX = "bytes="
        const val FALLBACK_MIME = "application/octet-stream"
        const val TAG = "LocalStreamServer"
    }
}
