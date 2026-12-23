package com.mochi.manager.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.URLConnection
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.concurrent.thread

object HttpServer : NetServer by WebServer(dav = false)
object WebDavServer : NetServer by WebServer(dav = true)

private val webFails = ConcurrentHashMap<String, LongArray>() // ip -> [count, lockedUntil]

/**
 * One small web server for both modes. HTTP mode is for a browser (a file page with buttons);
 * WebDAV mode adds the WebDAV methods so a PC can mount the phone as a drive.
 */
class WebServer(private val dav: Boolean) : NetServer {
    override var running by mutableStateOf(false)
        private set
    override var address by mutableStateOf("")
        private set
    override var error by mutableStateOf<String?>(null)
        private set

    private var server: ServerSocket? = null
    private var pool: ExecutorService? = null
    private val sessions = Collections.synchronizedSet(HashSet<Socket>())

    @Synchronized
    override fun start(cfg: ServerConfig): Boolean {
        if (running) return true
        error = null
        val ip = PcServer.localIp()
        if (ip == null) {
            error = "Connect to Wi-Fi (or turn on the hotspot) first"
            return false
        }
        return try {
            val ss = ServerSocket()
            ss.reuseAddress = true
            ss.bind(InetSocketAddress(cfg.port))
            server = ss
            pool = Executors.newCachedThreadPool()
            running = true
            address = "http://$ip:${cfg.port}"
            thread(name = "web-accept", isDaemon = true) {
                while (!ss.isClosed) {
                    val s = try { ss.accept() } catch (_: Exception) { break }
                    sessions.add(s)
                    try {
                        pool?.execute {
                            WebSession(s, cfg, dav).run()
                            sessions.remove(s)
                        }
                    } catch (_: Exception) {
                        try { s.close() } catch (_: Exception) {}
                    }
                }
            }
            true
        } catch (e: Exception) {
            error = e.message ?: "Couldn't start the server"
            running = false
            false
        }
    }

    @Synchronized
    override fun stop() {
        running = false
        address = ""
        try { server?.close() } catch (_: Exception) {}
        server = null
        sessions.toList().forEach { try { it.close() } catch (_: Exception) {} }
        sessions.clear()
        pool?.shutdownNow()
        pool = null
    }
}

private class Req(
    val method: String,
    val path: String,
    val query: String,
    val headers: Map<String, String>,
    private val inp: InputStream,
) {
    var consumed = false
    val length: Long = headers["content-length"]?.toLongOrNull() ?: 0L
    val chunked = headers["transfer-encoding"]?.contains("chunked", true) == true
    val hasBody get() = chunked || length > 0
    val keepAlive get() = headers["connection"]?.equals("close", true) != true

    fun body(): InputStream {
        consumed = true
        return if (chunked) ChunkedStream(inp) else LimitedStream(inp, length)
    }
}

private class LimitedStream(private val src: InputStream, private var left: Long) : InputStream() {
    override fun read(): Int {
        if (left <= 0) return -1
        val b = src.read()
        if (b >= 0) left--
        return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (left <= 0) return -1
        val n = src.read(b, off, minOf(len.toLong(), left).toInt())
        if (n > 0) left -= n
        return n
    }
}

private class ChunkedStream(private val src: InputStream) : InputStream() {
    private var left = 0L
    private var done = false

    private fun line(): String {
        val sb = StringBuilder()
        while (true) {
            val c = src.read()
            if (c < 0 || c == '\n'.code) break
            if (c != '\r'.code) sb.append(c.toChar())
        }
        return sb.toString()
    }

    override fun read(): Int {
        val one = ByteArray(1)
        return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (done) return -1
        if (left == 0L) {
            val size = line().substringBefore(';').trim().toLongOrNull(16) ?: -1L
            if (size <= 0) {
                if (size == 0L) line()
                done = true
                return -1
            }
            left = size
        }
        val n = src.read(b, off, minOf(len.toLong(), left).toInt())
        if (n > 0) {
            left -= n
            if (left == 0L) line()
        }
        return n
    }
}

private class WebSession(private val sock: Socket, private val c: ServerConfig, private val dav: Boolean) {
    private val root = File(c.root).canonicalFile
    private val inp = BufferedInputStream(sock.getInputStream(), 65536)
    private val out = BufferedOutputStream(sock.getOutputStream(), 65536)

    fun run() {
        try {
            sock.soTimeout = 60_000
            while (true) {
                val req = readRequest() ?: break
                val reusable = dispatch(req)
                out.flush()
                if (!reusable || !req.keepAlive || (req.hasBody && !req.consumed)) break
            }
        } catch (_: Exception) {
        } finally {
            try { sock.close() } catch (_: Exception) {}
        }
    }

    // ---- reading and writing HTTP

    private fun readLine(): String? {
        val sb = StringBuilder()
        while (true) {
            val b = inp.read()
            if (b < 0) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) break
            if (b != '\r'.code) sb.append(b.toChar())
            if (sb.length > 16384) throw java.io.IOException("Line too long")
        }
        return sb.toString()
    }

    private fun readRequest(): Req? {
        var first = readLine() ?: return null
        while (first.isEmpty()) first = readLine() ?: return null
        val parts = first.split(" ")
        if (parts.size < 2) return null
        val headers = HashMap<String, String>()
        while (true) {
            val l = readLine() ?: return null
            if (l.isEmpty()) break
            val i = l.indexOf(':')
            if (i > 0) headers[l.substring(0, i).trim().lowercase()] = l.substring(i + 1).trim()
        }
        var target = parts[1]
        if (target.startsWith("http://") || target.startsWith("https://")) {
            target = try { URI(target).rawPath ?: "/" } catch (_: Exception) { "/" }
        }
        val q = target.indexOf('?')
        val rawPath = if (q >= 0) target.substring(0, q) else target
        val query = if (q >= 0) target.substring(q + 1) else ""
        val path = try { URLDecoder.decode(rawPath.replace("+", "%2B"), "UTF-8") } catch (_: Exception) { rawPath }
        return Req(parts[0].uppercase(), path, query, headers, inp)
    }

    private fun send(code: Int, headers: Map<String, String> = emptyMap(), body: ByteArray = ByteArray(0), sendBody: Boolean = true) {
        val sb = StringBuilder("HTTP/1.1 $code ${statusText(code)}\r\n")
        sb.append("Content-Length: ${body.size}\r\n")
        headers.forEach { (k, v) -> sb.append(k).append(": ").append(v).append("\r\n") }
        sb.append("\r\n")
        out.write(sb.toString().toByteArray(Charsets.ISO_8859_1))
        if (sendBody) out.write(body)
    }

    private fun text(code: Int, msg: String) =
        send(code, mapOf("Content-Type" to "text/plain; charset=utf-8"), msg.toByteArray())

    private fun statusText(code: Int) = when (code) {
        200 -> "OK"; 201 -> "Created"; 204 -> "No Content"; 206 -> "Partial Content"; 207 -> "Multi-Status"
        400 -> "Bad Request"; 401 -> "Unauthorized"; 403 -> "Forbidden"; 404 -> "Not Found"
        405 -> "Method Not Allowed"; 409 -> "Conflict"; 412 -> "Precondition Failed"
        416 -> "Range Not Satisfiable"; 429 -> "Too Many Requests"; 500 -> "Server Error"
        else -> "OK"
    }

    // ---- login

    private fun authorized(r: Req): Boolean {
        if (!c.passwordOn) return true
        val ip = sock.inetAddress.hostAddress ?: ""
        val rec = webFails[ip]
        if (rec != null && rec[1] > System.currentTimeMillis()) return false
        val h = r.headers["authorization"] ?: return false
        if (!h.startsWith("Basic ", true)) return false
        val decoded = try { String(Base64.getDecoder().decode(h.substring(6).trim()), Charsets.UTF_8) } catch (_: Exception) { return false }
        val i = decoded.indexOf(':')
        if (i < 0) return false
        val ok = decoded.substring(0, i) == c.user &&
            MessageDigest.isEqual(decoded.substring(i + 1).toByteArray(), c.password.toByteArray())
        if (!ok) {
            val e = webFails.getOrPut(ip) { LongArray(2) }
            e[0]++
            if (e[0] >= 5) {
                e[0] = 0
                e[1] = System.currentTimeMillis() + 60_000
            }
        }
        return ok
    }

    // ---- paths

    private fun fileFor(urlPath: String): File? {
        val f = try { File(root, urlPath).canonicalFile } catch (_: Exception) { return null }
        return if (f.path == root.path || f.path.startsWith(root.path + File.separator)) f else null
    }

    private fun hrefFor(f: File): String {
        val rel = f.path.removePrefix(root.path).replace(File.separatorChar, '/')
        val enc = rel.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        var h = if (enc.isEmpty()) "/" else enc
        if (f.isDirectory && !h.endsWith("/")) h += "/"
        return h
    }

    private fun destOf(r: Req): File? {
        val d = r.headers["destination"] ?: return null
        val p0 = try { URI(d).rawPath } catch (_: Exception) { null }
        val p = p0 ?: return null
        return fileFor(try { URLDecoder.decode(p.replace("+", "%2B"), "UTF-8") } catch (_: Exception) { p })
    }

    private fun gmt(t: Long) = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("GMT") }.format(Date(t))

    private fun iso(t: Long) = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(t))

    private fun xml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun mime(f: File) = URLConnection.guessContentTypeFromName(f.name) ?: "application/octet-stream"

    // ---- request handling

    private fun dispatch(r: Req): Boolean {
        if (!authorized(r)) {
            val ip = sock.inetAddress.hostAddress ?: ""
            if ((webFails[ip]?.get(1) ?: 0L) > System.currentTimeMillis()) {
                text(429, "Too many wrong tries. Wait a minute.")
            } else {
                send(401, mapOf("WWW-Authenticate" to "Basic realm=\"MochiManager\"", "Content-Type" to "text/plain"), "Login required".toByteArray())
            }
            return false
        }
        when (r.method) {
            "OPTIONS" -> {
                val allow = "OPTIONS, GET, HEAD, PUT, DELETE, MKCOL, MOVE, COPY, POST" + if (dav) ", PROPFIND, PROPPATCH, LOCK, UNLOCK" else ""
                val h = mutableMapOf("Allow" to allow)
                if (dav) {
                    h["DAV"] = "1, 2"
                    h["MS-Author-Via"] = "DAV"
                }
                send(200, h)
            }
            "GET", "HEAD" -> get(r)
            "PUT" -> put(r)
            "DELETE" -> delete(r)
            "MKCOL" -> mkcol(r)
            "MOVE" -> transfer(r, move = true)
            "COPY" -> transfer(r, move = false)
            "POST" -> post(r)
            "PROPFIND" -> if (dav) propfind(r) else text(405, "Not allowed")
            "PROPPATCH" -> if (dav) proppatch(r) else text(405, "Not allowed")
            "LOCK" -> if (dav) lock(r) else text(405, "Not allowed")
            "UNLOCK" -> if (dav) send(204) else text(405, "Not allowed")
            else -> text(405, "Not allowed")
        }
        return true
    }

    private fun drain(r: Req) {
        if (r.hasBody && !r.consumed) {
            val b = r.body()
            val buf = ByteArray(8192)
            var total = 0
            while (total < 1_000_000) {
                val n = b.read(buf)
                if (n < 0) break
                total += n
            }
        }
    }

    private fun get(r: Req) {
        val f = fileFor(r.path)
        val head = r.method == "HEAD"
        if (f == null || !f.exists()) return text(404, "Not found")
        if (f.isDirectory) {
            val page = listing(f, r.path).toByteArray()
            return send(200, mapOf("Content-Type" to "text/html; charset=utf-8"), page, !head)
        }
        val len = f.length()
        var start = 0L
        var end = len - 1
        var partial = false
        val m = r.headers["range"]?.let { Regex("bytes=(\\d*)-(\\d*)").matchEntire(it.trim()) }
        if (m != null && len > 0) {
            val a = m.groupValues[1]
            val b = m.groupValues[2]
            if (a.isEmpty() && b.isNotEmpty()) {
                start = maxOf(0L, len - b.toLong())
            } else if (a.isNotEmpty()) {
                start = a.toLong()
                if (b.isNotEmpty()) end = minOf(end, b.toLong())
            }
            partial = true
            if (start > end || start >= len) return send(416, mapOf("Content-Range" to "bytes */$len"))
        }
        val size = if (len == 0L) 0L else end - start + 1
        val sb = StringBuilder("HTTP/1.1 ${if (partial) 206 else 200} ${statusText(if (partial) 206 else 200)}\r\n")
        sb.append("Content-Length: $size\r\nContent-Type: ${mime(f)}\r\nAccept-Ranges: bytes\r\nLast-Modified: ${gmt(f.lastModified())}\r\n")
        if (partial) sb.append("Content-Range: bytes $start-$end/$len\r\n")
        sb.append("\r\n")
        out.write(sb.toString().toByteArray(Charsets.ISO_8859_1))
        if (head || size == 0L) return
        RandomAccessFile(f, "r").use { raf ->
            raf.seek(start)
            val buf = ByteArray(65536)
            var left = size
            while (left > 0) {
                val n = raf.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                if (n < 0) break
                out.write(buf, 0, n)
                left -= n
            }
        }
    }

    private fun put(r: Req) {
        val f = fileFor(r.path)
        if (f == null || f.parentFile?.isDirectory != true || f.isDirectory) return text(409, "Can't write there")
        val exists = f.exists()
        if (exists && !c.canEdit) return text(403, "Edit file is turned off")
        if (!exists && !c.canUpload) return text(403, "Upload is turned off")
        if (r.headers["expect"]?.contains("100-continue", true) == true) {
            out.write("HTTP/1.1 100 Continue\r\n\r\n".toByteArray())
            out.flush()
        }
        val body = r.body()
        FileOutputStream(f).use { o ->
            val buf = ByteArray(65536)
            while (true) {
                val n = body.read(buf)
                if (n < 0) break
                o.write(buf, 0, n)
            }
        }
        ActionLog.add(LogKind.RECEIVED, "Upload: ${f.name}", f.path)
        send(if (exists) 204 else 201)
    }

    private fun delete(r: Req) {
        val f = fileFor(r.path)
        if (!c.canDelete) return text(403, "Delete is turned off")
        if (f == null || !f.exists() || f.path == root.path) return text(404, "Not found")
        if (f.deleteRecursively()) {
            ActionLog.add(LogKind.ACTION, "Deleted ${f.name} from the network", f.parent)
            send(204)
        } else {
            text(500, "Couldn't delete")
        }
    }

    private fun mkcol(r: Req) {
        drain(r)
        val f = fileFor(r.path)
        if (!c.canCreateFolder) return text(403, "Create folder is turned off")
        if (f == null) return text(403, "Not allowed")
        if (f.exists()) return text(405, "Already exists")
        if (f.parentFile?.isDirectory != true) return text(409, "Parent folder is missing")
        if (f.mkdir()) {
            ActionLog.add(LogKind.ACTION, "Created folder ${f.name} from the network", f.path)
            send(201)
        } else {
            text(500, "Couldn't create folder")
        }
    }

    private fun transfer(r: Req, move: Boolean) {
        drain(r)
        val src = fileFor(r.path)
        val dst = destOf(r)
        if (move && !c.canRename) return text(403, "Rename is turned off")
        if (!move && !c.canCopy) return text(403, "Copy is turned off")
        if (src == null || !src.exists()) return text(404, "Not found")
        if (dst == null) return text(400, "Bad destination")
        if (src.path == root.path || dst.path == root.path || dst.path.startsWith(src.path + File.separator)) {
            return text(403, "Not allowed")
        }
        val existed = dst.exists()
        if (existed && r.headers["overwrite"]?.uppercase() == "F") return text(412, "Already exists")
        if (existed && !c.canEdit) return text(403, "Edit file is turned off, so existing files stay")
        if (dst.parentFile?.isDirectory != true) return text(409, "Destination folder is missing")
        if (existed && src.path != dst.path) dst.deleteRecursively()
        val ok = if (move) {
            src.renameTo(dst) || (src.copyRecursively(dst, true) && src.deleteRecursively())
        } else {
            src.copyRecursively(dst, true)
        }
        if (!ok) return text(500, "Couldn't finish")
        ActionLog.add(LogKind.ACTION, (if (move) "Moved " else "Copied ") + "${src.name} to ${dst.name} from the network", dst.path)
        send(if (existed) 204 else 201)
    }

    private fun post(r: Req) {
        drain(r)
        val f = fileFor(r.path)
        if (f == null || !f.exists() || f.path == root.path) return text(404, "Not found")
        when (r.query) {
            "op=zip" -> {
                if (!c.canCompress) return text(403, "Compress is turned off")
                var target = File(f.parentFile, f.name + ".zip")
                var n = 2
                while (target.exists()) target = File(f.parentFile, "${f.name} ($n).zip").also { n++ }
                val err = ZipOps.compress(listOf(f.path), target)
                if (err != null) return text(500, err)
                ActionLog.add(LogKind.ACTION, "Compressed ${f.name} from the network", target.path)
                text(200, "OK")
            }
            "op=unzip" -> {
                if (!c.canExtract) return text(403, "Extract is turned off")
                if (!f.isFile || !f.name.endsWith(".zip", true)) return text(400, "Only .zip files can be extracted")
                val dest = ZipOps.freeFolder(f)
                val err = ZipOps.extract(f, dest)
                if (err != null) return text(500, err)
                ActionLog.add(LogKind.ACTION, "Extracted ${f.name} from the network", dest.path)
                text(200, "OK")
            }
            else -> text(400, "Unknown action")
        }
    }

    // ---- WebDAV

    private fun propEntry(f: File): String {
        val sb = StringBuilder("<D:response><D:href>${xml(hrefFor(f))}</D:href><D:propstat><D:prop>")
        sb.append("<D:displayname>${xml(if (f.path == root.path) "" else f.name)}</D:displayname>")
        if (f.isDirectory) {
            sb.append("<D:resourcetype><D:collection/></D:resourcetype>")
        } else {
            sb.append("<D:resourcetype/><D:getcontentlength>${f.length()}</D:getcontentlength>")
            sb.append("<D:getcontenttype>${xml(mime(f))}</D:getcontenttype>")
        }
        sb.append("<D:getlastmodified>${gmt(f.lastModified())}</D:getlastmodified>")
        sb.append("<D:creationdate>${iso(f.lastModified())}</D:creationdate>")
        sb.append("</D:prop><D:status>HTTP/1.1 200 OK</D:status></D:propstat></D:response>")
        return sb.toString()
    }

    private fun propfind(r: Req) {
        drain(r)
        val f = fileFor(r.path)
        if (f == null || !f.exists()) return text(404, "Not found")
        val sb = StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?><D:multistatus xmlns:D=\"DAV:\">")
        sb.append(propEntry(f))
        if (f.isDirectory && r.headers["depth"] != "0") {
            f.listFiles()?.sortedBy { it.name.lowercase() }?.forEach { sb.append(propEntry(it)) }
        }
        sb.append("</D:multistatus>")
        send(207, mapOf("Content-Type" to "application/xml; charset=utf-8"), sb.toString().toByteArray())
    }

    private fun proppatch(r: Req) {
        drain(r)
        val f = fileFor(r.path)
        if (f == null || !f.exists()) return text(404, "Not found")
        val body = "<?xml version=\"1.0\" encoding=\"utf-8\"?><D:multistatus xmlns:D=\"DAV:\"><D:response>" +
            "<D:href>${xml(hrefFor(f))}</D:href><D:propstat><D:prop/><D:status>HTTP/1.1 200 OK</D:status></D:propstat></D:response></D:multistatus>"
        send(207, mapOf("Content-Type" to "application/xml; charset=utf-8"), body.toByteArray())
    }

    private fun lock(r: Req) {
        drain(r)
        val token = "opaquelocktoken:${UUID.randomUUID()}"
        val body = "<?xml version=\"1.0\" encoding=\"utf-8\"?><D:prop xmlns:D=\"DAV:\"><D:lockdiscovery><D:activelock>" +
            "<D:locktype><D:write/></D:locktype><D:lockscope><D:exclusive/></D:lockscope><D:depth>0</D:depth>" +
            "<D:owner>mochi</D:owner><D:timeout>Second-3600</D:timeout>" +
            "<D:locktoken><D:href>$token</D:href></D:locktoken></D:activelock></D:lockdiscovery></D:prop>"
        send(200, mapOf("Content-Type" to "application/xml; charset=utf-8", "Lock-Token" to "<$token>"), body.toByteArray())
    }

    // ---- the browser page

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun size(n: Long): String = when {
        n >= 1L shl 30 -> String.format(Locale.US, "%.1f GB", n / 1073741824.0)
        n >= 1L shl 20 -> String.format(Locale.US, "%.1f MB", n / 1048576.0)
        n >= 1L shl 10 -> String.format(Locale.US, "%.1f KB", n / 1024.0)
        else -> "$n B"
    }

    private fun listing(dir: File, urlPath: String): String {
        val here = hrefFor(dir)
        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
        sb.append("<title>${esc(dir.name.ifEmpty { "Storage" })}</title><style>")
        sb.append("body{font-family:sans-serif;margin:0;background:#fff8f0;color:#3a3150}header{background:#8e7be6;color:#fff;padding:14px 18px;font-size:18px}")
        sb.append("main{padding:12px 18px}table{width:100%;border-collapse:collapse}td{padding:8px 6px;border-bottom:1px solid #e9e2f5}")
        sb.append("a{color:#3a3150;text-decoration:none}.s{color:#7d7595;font-size:13px;white-space:nowrap}button{border:0;background:#e6dffa;border-radius:8px;padding:5px 9px;margin-left:4px;color:#3a3150}")
        sb.append(".bar{margin-bottom:10px}</style></head><body data-p=\"${esc(here)}\"><header>MochiManager &middot; ${esc(here)}</header><main><div class=\"bar\">")
        if (c.canUpload) sb.append("<input type=\"file\" multiple onchange=\"up(this)\"> ")
        if (c.canCreateFolder) sb.append("<button onclick=\"mk()\">New folder</button>")
        sb.append("</div><table>")
        if (dir.path != root.path) sb.append("<tr><td colspan=\"3\"><a href=\"../\">&#8593; Up</a></td></tr>")
        val items = dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
        for (f in items) {
            val href = hrefFor(f)
            sb.append("<tr><td><a href=\"${esc(href)}\">${if (f.isDirectory) "&#128193; " else "&#128196; "}${esc(f.name)}</a></td>")
            sb.append("<td class=\"s\">${if (f.isDirectory) "" else size(f.length())}<br>${gmt(f.lastModified()).substring(5, 16)}</td><td style=\"text-align:right\">")
            val n = "data-n=\"${esc(f.name)}\""
            if (c.canRename) sb.append("<button $n onclick=\"ren(this)\">Rename</button>")
            if (c.canCopy) sb.append("<button $n onclick=\"cp(this)\">Copy</button>")
            if (c.canCompress) sb.append("<button $n onclick=\"zip(this)\">Zip</button>")
            if (c.canExtract && f.isFile && f.name.endsWith(".zip", true)) sb.append("<button $n onclick=\"unzip(this)\">Unzip</button>")
            if (c.canDelete) sb.append("<button $n onclick=\"del(this)\">Delete</button>")
            sb.append("</td></tr>")
        }
        sb.append("</table></main><script>")
        sb.append(PAGE_JS)
        sb.append("</script></body></html>")
        return sb.toString()
    }

    companion object {
        private const val PAGE_JS = """
const P=document.body.dataset.p;
async function call(m,n,h,q){const r=await fetch(P+encodeURIComponent(n)+(q||''),{method:m,headers:h||{}});if(!r.ok){alert((await r.text())||r.status)}else location.reload()}
function del(b){if(confirm('Delete '+b.dataset.n+'?'))call('DELETE',b.dataset.n)}
function ren(b){const t=prompt('New name',b.dataset.n);if(t)call('MOVE',b.dataset.n,{'Destination':P+encodeURIComponent(t)})}
function cp(b){call('COPY',b.dataset.n,{'Destination':P+encodeURIComponent('Copy of '+b.dataset.n)})}
function zip(b){call('POST',b.dataset.n,{},'?op=zip')}
function unzip(b){call('POST',b.dataset.n,{},'?op=unzip')}
function mk(){const t=prompt('Folder name');if(t)call('MKCOL',t)}
async function up(i){for(const f of i.files){const r=await fetch(P+encodeURIComponent(f.name),{method:'PUT',body:f});if(!r.ok){alert(f.name+': '+(await r.text()));break}}location.reload()}
"""
    }
}
