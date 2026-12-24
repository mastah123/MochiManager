package com.mochi.manager.data

import android.webkit.MimeTypeMap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * View on PC: a small web server so a browser on the same Wi-Fi can browse, download,
 * upload, rename and delete files. Everything needs the PIN shown on the phone.
 */
object PcServer {
    var running by mutableStateOf(false)
        private set
    var address by mutableStateOf("")
        private set
    var pin by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** The UI sets this to the storage roots before starting. */
    @Volatile var roots: List<String> = emptyList()
    @Volatile var pageHtml: String = ""

    private var server: ServerSocket? = null
    private var pool = Executors.newCachedThreadPool()
    private var token = ""
    private val random = SecureRandom()
    private val fails = ConcurrentHashMap<String, LongArray>() // ip -> [count, lockedUntil]

    /** How likely an interface is the one other devices on your Wi-Fi/hotspot can reach. */
    private fun score(name: String): Int = when {
        name.startsWith("wlan") || name.startsWith("swlan") || name.startsWith("ap") || name.startsWith("softap") -> 100
        name.startsWith("eth") || name.startsWith("rndis") || name.startsWith("ncm") || name.startsWith("usb") -> 80
        name.startsWith("p2p") -> 40
        listOf("rmnet", "ccmni", "pdp", "ppp", "tun", "dummy", "v4-", "clat", "rev_", "tap", "sit", "ip6", "vpn", "wg").any { name.startsWith(it) } -> 0
        else -> 20
    }

    /** Every private IPv4 address of this phone as (interface name, address), best guess first. */
    fun allIps(): List<Pair<String, String>> {
        val all = try { NetworkInterface.getNetworkInterfaces()?.toList().orEmpty() } catch (_: Exception) { emptyList() }
        return all.filter { it.isUp && !it.isLoopback }
            .flatMap { ni -> ni.inetAddresses.toList().filterIsInstance<Inet4Address>().filter { it.isSiteLocalAddress }.map { ni.name to it.hostAddress!! } }
            .sortedByDescending { score(it.first) }
    }

    /**
     * The phone's Wi-Fi address. Mobile data also has a private 10.x address on most phones,
     * so the interface name decides, not just "private".
     */
    fun localIp(): String? {
        val list = allIps()
        return (list.firstOrNull { score(it.first) > 0 } ?: list.firstOrNull())?.second
    }

    @Synchronized
    fun start(): Boolean {
        if (running) return true
        val ip = localIp()
        if (ip == null) {
            error = "Connect to Wi-Fi first"
            return false
        }
        var socket: ServerSocket? = null
        for (port in 8080..8090) {
            try {
                socket = ServerSocket(port, 50)
                break
            } catch (_: Exception) {
            }
        }
        if (socket == null) {
            error = "Couldn't open a port"
            return false
        }
        server = socket
        pool = Executors.newCachedThreadPool()
        pin = String.format("%04d", random.nextInt(10000))
        token = ByteArray(16).also { random.nextBytes(it) }.joinToString("") { "%02x".format(it) }
        fails.clear()
        address = "http://$ip:${socket.localPort}"
        error = null
        running = true
        Thread {
            while (true) {
                val client = try { socket.accept() } catch (_: Exception) { break }
                pool.execute { handle(client) }
            }
        }.start()
        return true
    }

    @Synchronized
    fun stop() {
        try { server?.close() } catch (_: Exception) { }
        server = null
        pool.shutdownNow()
        running = false
        address = ""
        pin = ""
        token = ""
    }

    // ---- HTTP ----

    private class Request(
        val method: String,
        val path: String,
        val query: Map<String, String>,
        val headers: Map<String, String>,
        val input: InputStream,
        val ip: String,
    ) {
        val length: Long get() = headers["content-length"]?.toLongOrNull() ?: 0L
    }

    private fun readLine(input: InputStream): String? {
        val sb = StringBuilder()
        while (true) {
            val b = input.read()
            if (b < 0) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) return sb.toString().trimEnd('\r')
            sb.append(b.toChar())
            if (sb.length > 8192) return null
        }
    }

    private fun handle(socket: Socket) {
        socket.use { s ->
            try {
                s.soTimeout = 60_000
                val input = BufferedInputStream(s.getInputStream())
                val out = s.getOutputStream()
                val first = readLine(input) ?: return
                val parts = first.split(" ")
                if (parts.size < 2) return
                val headers = HashMap<String, String>()
                while (true) {
                    val line = readLine(input) ?: break
                    if (line.isEmpty()) break
                    val i = line.indexOf(':')
                    if (i > 0) headers[line.substring(0, i).trim().lowercase()] = line.substring(i + 1).trim()
                }
                val rawTarget = parts[1]
                val path = rawTarget.substringBefore('?')
                val query = HashMap<String, String>()
                rawTarget.substringAfter('?', "").split('&').filter { it.isNotEmpty() }.forEach {
                    val k = URLDecoder.decode(it.substringBefore('='), "UTF-8")
                    val v = URLDecoder.decode(it.substringAfter('=', ""), "UTF-8")
                    query[k] = v
                }
                val ip = (s.inetAddress as? InetAddress)?.hostAddress ?: "?"
                route(Request(parts[0], path, query, headers, input, ip), out)
            } catch (_: Exception) {
            }
        }
    }

    private fun respond(out: OutputStream, code: Int, type: String, body: ByteArray, extra: String = "") {
        val status = when (code) { 200 -> "OK"; 206 -> "Partial Content"; 400 -> "Bad Request"; 401 -> "Unauthorized"; 403 -> "Forbidden"; 404 -> "Not Found"; 429 -> "Too Many Requests"; else -> "Error" }
        val head = "HTTP/1.1 $code $status\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\nCache-Control: no-store\r\nConnection: close\r\n$extra\r\n"
        out.write(head.toByteArray())
        out.write(body)
        out.flush()
    }

    private fun json(out: OutputStream, code: Int, body: String) =
        respond(out, code, "application/json; charset=utf-8", body.toByteArray())

    private fun esc(s: String) = buildString {
        for (c in s) when (c) {
            '"' -> append("\\\""); '\\' -> append("\\\\"); '\n' -> append("\\n"); '\r' -> append("\\r"); '\t' -> append("\\t")
            else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
        }
    }

    private fun authed(r: Request): Boolean {
        val cookie = r.headers["cookie"] ?: return false
        val value = cookie.split(';').map { it.trim() }.firstOrNull { it.startsWith("mochi=") }?.removePrefix("mochi=") ?: return false
        return token.isNotEmpty() && MessageDigest.isEqual(value.toByteArray(), token.toByteArray())
    }

    private fun safe(path: String?): File? {
        if (path.isNullOrEmpty()) return null
        val f = try { File(path).canonicalFile } catch (_: Exception) { return null }
        val ok = roots.any { r ->
            val root = try { File(r).canonicalPath } catch (_: Exception) { r }
            f.path == root || f.path.startsWith("$root/")
        }
        return if (ok) f else null
    }

    private fun route(r: Request, out: OutputStream) {
        if (r.method == "GET" && (r.path == "/" || r.path == "/index.html")) {
            return respond(out, 200, "text/html; charset=utf-8", pageHtml.toByteArray())
        }
        if (r.method == "POST" && r.path == "/login") {
            if (r.headers["x-mochi"] != "1") return json(out, 403, "{\"error\":\"bad request\"}")
            val lock = fails.getOrPut(r.ip) { longArrayOf(0, 0) }
            if (System.currentTimeMillis() < lock[1]) return json(out, 429, "{\"error\":\"Too many tries. Wait a minute.\"}")
            val buf = ByteArray(minOf(r.length, 64L).toInt())
            var got = 0
            while (got < buf.size) {
                val n = r.input.read(buf, got, buf.size - got)
                if (n < 0) break
                got += n
            }
            val body = String(buf, 0, got)
            if (pin.isNotEmpty() && MessageDigest.isEqual(body.trim().toByteArray(), pin.toByteArray())) {
                lock[0] = 0
                return respond(out, 200, "application/json", "{\"ok\":true}".toByteArray(),
                    "Set-Cookie: mochi=$token; Path=/; HttpOnly; SameSite=Strict\r\n")
            }
            lock[0]++
            if (lock[0] >= 5) { lock[0] = 0; lock[1] = System.currentTimeMillis() + 60_000 }
            return json(out, 401, "{\"error\":\"Wrong PIN\"}")
        }
        if (!authed(r)) return json(out, 401, "{\"error\":\"login\"}")
        if (r.method == "POST" && r.headers["x-mochi"] != "1") return json(out, 403, "{\"error\":\"bad request\"}")

        when (r.path) {
            "/api/roots" -> {
                val items = roots.joinToString(",") {
                    val f = File(it)
                    "{\"name\":\"${esc(if (f.path == roots.first()) "Internal storage" else f.name)}\",\"path\":\"${esc(f.path)}\"}"
                }
                json(out, 200, "[$items]")
            }
            "/api/list" -> {
                val dir = safe(r.query["path"])
                if (dir == null || !dir.isDirectory) return json(out, 404, "{\"error\":\"Not found\"}")
                val items = (dir.listFiles() ?: emptyArray())
                    .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                    .joinToString(",") {
                        "{\"name\":\"${esc(it.name)}\",\"dir\":${it.isDirectory},\"size\":${if (it.isDirectory) 0 else it.length()},\"modified\":${it.lastModified()}}"
                    }
                json(out, 200, "{\"path\":\"${esc(dir.path)}\",\"items\":[$items]}")
            }
            "/file" -> serveFile(r, out)
            "/api/upload" -> {
                val dir = safe(r.query["path"])
                val name = r.query["name"].orEmpty()
                if (r.method != "POST" || dir == null || !dir.isDirectory || name.isEmpty() || name.contains('/') || name.contains('\\') || name == "..") {
                    return json(out, 400, "{\"error\":\"Bad upload\"}")
                }
                var target = File(dir, name)
                var n = 2
                while (target.exists()) {
                    target = File(dir, "${File(name).nameWithoutExtension} ($n)${File(name).extension.let { if (it.isEmpty()) "" else ".$it" }}")
                    n++
                }
                val part = File(dir, ".${target.name}.part")
                var left = r.length
                try {
                    part.outputStream().use { o ->
                        val buf = ByteArray(64 * 1024)
                        while (left > 0) {
                            val read = r.input.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                            if (read < 0) break
                            o.write(buf, 0, read)
                            left -= read
                        }
                    }
                    if (left > 0) { part.delete(); return json(out, 400, "{\"error\":\"Upload cut off\"}") }
                    part.renameTo(target)
                    ActionLog.add(LogKind.RECEIVED, "Uploaded from PC: ${target.name}", target.path)
                    json(out, 200, "{\"ok\":true,\"name\":\"${esc(target.name)}\"}")
                } catch (e: Exception) {
                    part.delete()
                    json(out, 400, "{\"error\":\"Couldn't save\"}")
                }
            }
            "/api/delete" -> {
                val f = safe(r.query["path"])
                if (r.method != "POST" || f == null || roots.any { File(it).canonicalPath == f.path }) return json(out, 400, "{\"error\":\"Can't delete this\"}")
                val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
                if (ok) ActionLog.add(LogKind.ACTION, "Deleted from PC: ${f.name}", f.parent)
                json(out, if (ok) 200 else 400, if (ok) "{\"ok\":true}" else "{\"error\":\"Couldn't delete\"}")
            }
            "/api/rename" -> {
                val f = safe(r.query["path"])
                val name = r.query["name"].orEmpty()
                if (r.method != "POST" || f == null || name.isEmpty() || name.contains('/') || name.contains('\\') || name == "..") {
                    return json(out, 400, "{\"error\":\"Bad name\"}")
                }
                val target = File(f.parentFile, name)
                if (target.exists()) return json(out, 400, "{\"error\":\"That name is already used\"}")
                val ok = f.renameTo(target)
                if (ok) ActionLog.add(LogKind.ACTION, "Renamed from PC: ${f.name} to $name", target.path)
                json(out, if (ok) 200 else 400, if (ok) "{\"ok\":true}" else "{\"error\":\"Couldn't rename\"}")
            }
            else -> json(out, 404, "{\"error\":\"Not found\"}")
        }
    }

    private fun serveFile(r: Request, out: OutputStream) {
        val f = safe(r.query["path"])
        if (f == null || !f.isFile) return json(out, 404, "{\"error\":\"Not found\"}")
        val total = f.length()
        var start = 0L
        var end = total - 1
        var partial = false
        r.headers["range"]?.let { h ->
            val m = Regex("bytes=(\\d*)-(\\d*)").find(h)
            if (m != null) {
                val a = m.groupValues[1]
                val b = m.groupValues[2]
                if (a.isNotEmpty()) { start = a.toLong(); if (b.isNotEmpty()) end = minOf(b.toLong(), total - 1) }
                else if (b.isNotEmpty()) { start = maxOf(0, total - b.toLong()) }
                partial = true
            }
        }
        if (start > end || start >= total) {
            if (total == 0L) { start = 0; end = -1; partial = false } else return json(out, 400, "{\"error\":\"Bad range\"}")
        }
        val length = end - start + 1
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "application/octet-stream"
        val disposition = if (r.query["dl"] == "1") "attachment" else "inline"
        val encoded = URLEncoder.encode(f.name, "UTF-8").replace("+", "%20")
        val head = buildString {
            append(if (partial) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n")
            append("Content-Type: $mime\r\nContent-Length: $length\r\nAccept-Ranges: bytes\r\n")
            if (partial) append("Content-Range: bytes $start-$end/$total\r\n")
            append("Content-Disposition: $disposition; filename*=UTF-8''$encoded\r\nConnection: close\r\n\r\n")
        }
        out.write(head.toByteArray())
        if (r.method == "HEAD" || length <= 0) { out.flush(); return }
        f.inputStream().use { input ->
            input.skip(start)
            val buf = ByteArray(64 * 1024)
            var left = length
            while (left > 0) {
                val n = input.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                if (n < 0) break
                out.write(buf, 0, n)
                left -= n
            }
        }
        out.flush()
    }
}
