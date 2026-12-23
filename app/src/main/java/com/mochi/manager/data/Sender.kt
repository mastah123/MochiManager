package com.mochi.manager.data

import android.content.Context
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/**
 * Sends files to a nearby phone over the Wi-Fi. Receive mode runs a small server that asks
 * "Accept or Decline" before anything is written; Share link serves the files to any browser.
 */
object Sender {
    const val PORT = 8090
    const val SHARE_PORT = 8091
    private const val SERVICE_TYPE = "_mochisend._tcp"

    class Item(val name: String, val size: Long, val open: () -> InputStream)
    class Peer(val name: String, val ip: String, val port: Int)
    class Incoming(val from: String, val files: List<Pair<String, Long>>) {
        val decision = CompletableFuture<Boolean>()
    }

    val items = mutableStateListOf<Item>()
    val nearby = mutableStateListOf<Peer>()
    var mode by mutableIntStateOf(0) // 0 Send, 1 Receive, 2 Share link
    var incoming by mutableStateOf<Incoming?>(null)
    var receiving by mutableStateOf(false)
        private set
    var sharing by mutableStateOf(false)
        private set
    var sending by mutableStateOf(false)
        private set
    var status by mutableStateOf("")
    var shareUrl by mutableStateOf("")
        private set

    private val main = Handler(Looper.getMainLooper())
    private val rnd = SecureRandom()
    @Volatile private var cancel = false
    private var recvSock: ServerSocket? = null
    private var shareSock: ServerSocket? = null
    @Volatile private var token = ""
    @Volatile private var shareToken = ""
    private var nsd: NsdManager? = null
    private var regL: NsdManager.RegistrationListener? = null
    private var browseL: NsdManager.DiscoveryListener? = null
    private val resolveQueue = ArrayDeque<NsdServiceInfo>()
    private var resolving = false

    val receiveDir: File get() = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MochiReceived")

    // ---- the list of files to send

    fun addPaths(paths: List<String>) {
        for (p in paths) {
            val f = File(p)
            if (f.isFile) items.add(Item(f.name, f.length()) { FileInputStream(f) })
            else if (f.isDirectory) f.walkTopDown().filter { it.isFile }.forEach { x -> items.add(Item(x.name, x.length()) { FileInputStream(x) }) }
        }
    }

    fun addUri(ctx: Context, uri: Uri) {
        var name = "file"
        var size = -1L
        try {
            ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val s = c.getColumnIndex(OpenableColumns.SIZE)
                    if (n >= 0) name = c.getString(n) ?: name
                    if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
                }
            }
        } catch (_: Exception) {
        }
        val app = ctx.applicationContext
        items.add(Item(name, size) { app.contentResolver.openInputStream(uri) ?: throw java.io.IOException("Can't open $name") })
    }

    // ---- tiny HTTP helpers

    private class Req(val method: String, val path: String, val query: Map<String, String>, val headers: Map<String, String>)

    private fun readLine(i: InputStream): String? {
        val sb = StringBuilder()
        while (true) {
            val b = i.read()
            if (b < 0) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) return sb.toString()
            if (b != '\r'.code) sb.append(b.toChar())
            if (sb.length > 8192) return null
        }
    }

    private fun readReq(i: InputStream): Req? {
        val first = readLine(i) ?: return null
        val parts = first.split(" ")
        if (parts.size < 2) return null
        val headers = HashMap<String, String>()
        while (true) {
            val l = readLine(i) ?: return null
            if (l.isEmpty()) break
            val k = l.indexOf(':')
            if (k > 0) headers[l.substring(0, k).trim().lowercase()] = l.substring(k + 1).trim()
        }
        val raw = parts[1]
        val path = raw.substringBefore('?')
        val q = HashMap<String, String>()
        if (raw.contains('?')) raw.substringAfter('?').split('&').forEach {
            val k = it.indexOf('=')
            if (k > 0) q[it.substring(0, k)] = try { URLDecoder.decode(it.substring(k + 1), "UTF-8") } catch (_: Exception) { "" }
        }
        return Req(parts[0], path, q, headers)
    }

    private fun respond(o: OutputStream, code: Int, text: String, type: String = "text/plain; charset=utf-8", extra: String = "") {
        val body = text.toByteArray()
        o.write("HTTP/1.1 $code X\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\n${extra}Connection: close\r\n\r\n".toByteArray())
        o.write(body)
        o.flush()
    }

    private fun newToken() = (1..8).map { "abcdefghjkmnpqrstuvwxyz23456789"[rnd.nextInt(31)] }.joinToString("")

    fun fmt(n: Long): String = when {
        n < 0 -> "?"
        n < 1024 -> "$n B"
        n < 1024 * 1024 -> "${n / 1024} KB"
        n < 1024L * 1024 * 1024 -> String.format("%.1f MB", n / 1048576.0)
        else -> String.format("%.2f GB", n / 1073741824.0)
    }

    // ---- receive

    fun startReceive(ctx: Context) {
        if (receiving) return
        val s = try { ServerSocket(PORT).also { it.reuseAddress = true } } catch (e: Exception) {
            status = "Can't listen on port $PORT: ${e.message}"
            return
        }
        recvSock = s
        receiving = true
        status = "Waiting for a phone to send files"
        Thread {
            while (!s.isClosed) {
                val c = try { s.accept() } catch (_: Exception) { break }
                Thread { handleRecv(c) }.start()
            }
        }.start()
        try {
            val m = ctx.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
            val info = NsdServiceInfo().apply {
                serviceName = "MochiManager ${Build.MODEL}"
                serviceType = SERVICE_TYPE
                port = PORT
            }
            val l = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(i: NsdServiceInfo) {}
                override fun onRegistrationFailed(i: NsdServiceInfo, e: Int) {}
                override fun onServiceUnregistered(i: NsdServiceInfo) {}
                override fun onUnregistrationFailed(i: NsdServiceInfo, e: Int) {}
            }
            m.registerService(info, NsdManager.PROTOCOL_DNS_SD, l)
            regL = l
        } catch (_: Exception) {
        }
        if (nsd == null) nsd = ctx.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    }

    fun stopReceive() {
        try { recvSock?.close() } catch (_: Exception) { }
        recvSock = null
        receiving = false
        token = ""
        regL?.let { try { nsd?.unregisterService(it) } catch (_: Exception) { } }
        regL = null
        incoming?.decision?.complete(false)
        status = ""
    }

    private fun safeName(n: String): String {
        val x = File(n.replace('\\', '/')).name.trim().trim('.')
        return x.ifEmpty { "file" }
    }

    private fun unique(dir: File, name: String): File {
        var f = File(dir, name)
        var i = 1
        val base = name.substringBeforeLast('.', name)
        val ext = if (name.contains('.')) "." + name.substringAfterLast('.') else ""
        while (f.exists()) f = File(dir, "$base ($i)$ext").also { i++ }
        return f
    }

    private fun handleRecv(s: Socket) {
        try {
            s.use {
                s.soTimeout = 30_000
                val i = BufferedInputStream(s.getInputStream())
                val o = s.getOutputStream()
                val r = readReq(i) ?: return
                val ip = s.inetAddress.hostAddress ?: "?"
                when {
                    r.method == "GET" && r.path == "/info" -> respond(o, 200, "MochiManager ${Build.MODEL}")
                    r.method == "POST" && r.path == "/offer" -> {
                        val len = r.headers["content-length"]?.toIntOrNull() ?: 0
                        if (len !in 1..65536) return respond(o, 400, "Bad request")
                        val body = ByteArray(len)
                        var got = 0
                        while (got < len) { val n = i.read(body, got, len - got); if (n < 0) return; got += n }
                        val files = String(body).lines().filter { it.isNotBlank() }.map {
                            val t = it.split('\t')
                            safeName(t[0]) to (t.getOrNull(1)?.toLongOrNull() ?: -1L)
                        }
                        if (incoming != null) return respond(o, 409, "Busy")
                        val inc = Incoming(ip, files)
                        main.post { incoming = inc }
                        val ok = try { inc.decision.get(60, TimeUnit.SECONDS) } catch (_: Exception) { false }
                        main.post { if (incoming === inc) incoming = null }
                        if (ok) {
                            token = newToken()
                            main.post { status = "Receiving from $ip ..." }
                            respond(o, 200, token)
                        } else {
                            respond(o, 403, "Declined")
                        }
                    }
                    r.method == "PUT" && r.path == "/file" -> {
                        val t = token
                        if (t.isEmpty() || r.query["token"] != t) return respond(o, 403, "No")
                        val len = r.headers["content-length"]?.toLongOrNull() ?: return respond(o, 411, "Length needed")
                        val dir = receiveDir
                        dir.mkdirs()
                        val name = safeName(r.query["name"] ?: "file")
                        val dest = unique(dir, name)
                        s.soTimeout = 60_000
                        var left = len
                        var done = 0L
                        val buf = ByteArray(65536)
                        dest.outputStream().use { out ->
                            while (left > 0) {
                                val n = i.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                                if (n < 0) break
                                out.write(buf, 0, n)
                                left -= n
                                done += n
                                if (done % (256 * 1024) < n) { val d = done; main.post { status = "Receiving ${dest.name}: ${fmt(d)} of ${fmt(len)}" } }
                            }
                        }
                        if (left > 0) {
                            dest.delete()
                            main.post { status = "Transfer was cut off" }
                            return
                        }
                        main.post { status = "Received ${dest.name}  (saved in Download/MochiReceived)" }
                        respond(o, 200, "OK")
                    }
                    else -> respond(o, 404, "Not found")
                }
            }
        } catch (_: Exception) {
        }
    }

    // ---- send

    fun cancelSend() { cancel = true }

    fun send(ip: String, port: Int) {
        val files = items.toList()
        if (files.isEmpty() || sending) return
        sending = true
        cancel = false
        status = "Waiting for $ip to accept ..."
        Thread {
            var result: String
            try {
                val body = files.joinToString("\n") { "${it.name.replace('\t', ' ').replace('\n', ' ')}\t${it.size}" }.toByteArray()
                val c = URL("http://$ip:$port/offer").openConnection() as HttpURLConnection
                c.requestMethod = "POST"
                c.doOutput = true
                c.connectTimeout = 5000
                c.readTimeout = 75_000
                c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { it.write(body) }
                val code = c.responseCode
                if (code == 403) throw java.io.IOException("The other phone declined")
                if (code == 409) throw java.io.IOException("The other phone is busy")
                if (code != 200) throw java.io.IOException("The other phone answered $code")
                val tok = c.inputStream.bufferedReader().readText().trim()
                c.disconnect()
                files.forEachIndexed { idx, f ->
                    if (cancel) throw java.io.IOException("Cancelled")
                    val u = URL("http://$ip:$port/file?name=${URLEncoder.encode(f.name, "UTF-8")}&token=$tok")
                    val h = u.openConnection() as HttpURLConnection
                    h.requestMethod = "PUT"
                    h.doOutput = true
                    h.connectTimeout = 5000
                    h.readTimeout = 60_000
                    var total = f.size
                    if (total >= 0) h.setFixedLengthStreamingMode(total) else throw java.io.IOException("Can't read the size of ${f.name}")
                    var done = 0L
                    f.open().use { ins ->
                        h.outputStream.use { out ->
                            val buf = ByteArray(65536)
                            while (true) {
                                if (cancel) throw java.io.IOException("Cancelled")
                                val n = ins.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                if (done % (256 * 1024) < n) { val d = done; val t = total; main.post { status = "Sending ${idx + 1}/${files.size}  ${f.name}: ${fmt(d)} of ${fmt(t)}" } }
                            }
                        }
                    }
                    if (h.responseCode != 200) throw java.io.IOException("${f.name} wasn't accepted (${h.responseCode})")
                    h.disconnect()
                }
                result = "Sent ${files.size} file${if (files.size == 1) "" else "s"}"
            } catch (e: Exception) {
                result = "Stopped: ${e.message ?: "failed"}"
            }
            main.post { status = result; sending = false }
        }.start()
    }

    // ---- nearby phones

    fun startBrowse(ctx: Context) {
        if (browseL != null) return
        val m = ctx.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
        nsd = m
        val me = PcServer.localIp()
        val l = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(si: NsdServiceInfo) {
                synchronized(resolveQueue) { resolveQueue.addLast(si) }
                nextResolve(me)
            }
            override fun onServiceLost(si: NsdServiceInfo) {
                main.post { nearby.removeAll { it.name == si.serviceName } }
            }
            override fun onDiscoveryStarted(t: String) {}
            override fun onDiscoveryStopped(t: String) {}
            override fun onStartDiscoveryFailed(t: String, e: Int) {}
            override fun onStopDiscoveryFailed(t: String, e: Int) {}
        }
        try {
            m.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, l)
            browseL = l
        } catch (_: Exception) {
        }
    }

    fun stopBrowse() {
        browseL?.let { try { nsd?.stopServiceDiscovery(it) } catch (_: Exception) { } }
        browseL = null
        main.post { nearby.clear() }
    }

    private fun nextResolve(me: String?) {
        val si: NsdServiceInfo = synchronized(resolveQueue) {
            if (resolving || resolveQueue.isEmpty()) return
            resolving = true
            resolveQueue.removeFirst()
        }
        fun done() {
            synchronized(resolveQueue) { resolving = false }
            nextResolve(me)
        }
        try {
            @Suppress("DEPRECATION")
            nsd?.resolveService(si, object : NsdManager.ResolveListener {
                override fun onResolveFailed(s: NsdServiceInfo, e: Int) { done() }
                override fun onServiceResolved(r: NsdServiceInfo) {
                    @Suppress("DEPRECATION")
                    val ip = r.host?.hostAddress
                    if (ip != null && ip != me) main.post {
                        nearby.removeAll { it.name == r.serviceName }
                        nearby.add(Peer(r.serviceName, ip, r.port))
                    }
                    done()
                }
            })
        } catch (_: Exception) {
            done()
        }
    }

    // ---- share link (any browser)

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun startShare() {
        if (sharing) return
        if (items.isEmpty()) { status = "Add some files first"; return }
        val ip = PcServer.localIp() ?: run { status = "Not on Wi-Fi"; return }
        val s = try { ServerSocket(SHARE_PORT).also { it.reuseAddress = true } } catch (e: Exception) {
            status = "Can't listen on port $SHARE_PORT: ${e.message}"
            return
        }
        shareSock = s
        shareToken = newToken()
        shareUrl = "http://$ip:$SHARE_PORT/$shareToken/"
        sharing = true
        val list = items.toList()
        Thread {
            while (!s.isClosed) {
                val c = try { s.accept() } catch (_: Exception) { break }
                Thread { handleShare(c, list) }.start()
            }
        }.start()
    }

    fun stopShare() {
        try { shareSock?.close() } catch (_: Exception) { }
        shareSock = null
        sharing = false
        shareUrl = ""
    }

    private fun handleShare(s: Socket, list: List<Item>) {
        try {
            s.use {
                s.soTimeout = 30_000
                val i = BufferedInputStream(s.getInputStream())
                val o = s.getOutputStream()
                val r = readReq(i) ?: return
                val base = "/$shareToken/"
                if (r.method != "GET" || !(r.path + (if (r.path.endsWith("/")) "" else "/")).startsWith(base)) return respond(o, 404, "Not found")
                val rest = r.path.removePrefix(base).removePrefix("/")
                if (rest.isEmpty()) {
                    val html = StringBuilder("<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'><title>Files</title>")
                    html.append("<body style='font-family:sans-serif;max-width:640px;margin:20px auto;padding:0 12px'><h2>Files from ${esc(Build.MODEL)}</h2>")
                    list.forEachIndexed { idx, f ->
                        html.append("<p><a href='f/$idx/${URLEncoder.encode(f.name, "UTF-8").replace("+", "%20")}'>${esc(f.name)}</a> <small>${fmt(f.size)}</small></p>")
                    }
                    return respond(o, 200, html.toString(), "text/html; charset=utf-8")
                }
                val idx = rest.removePrefix("f/").substringBefore('/').toIntOrNull()
                val f = (if (rest.startsWith("f/") && idx != null) list.getOrNull(idx) else null)
                    ?: return respond(o, 404, "Not found")
                val name = URLEncoder.encode(f.name, "UTF-8").replace("+", "%20")
                val len = if (f.size >= 0) "Content-Length: ${f.size}\r\n" else ""
                o.write("HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\n${len}Content-Disposition: attachment; filename*=UTF-8''$name\r\nConnection: close\r\n\r\n".toByteArray())
                s.soTimeout = 0
                f.open().use { it.copyTo(o, 65536) }
                o.flush()
            }
        } catch (_: Exception) {
        }
    }
}
