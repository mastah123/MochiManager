package com.mochi.manager.data

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

/** One remote file or folder in an FTP listing. */
data class RemoteItem(val name: String, val isDir: Boolean, val size: Long, val date: String)

/** A small FTP client (passive mode, no TLS). Call its functions from a background thread. */
class FtpClient {
    private var sock: Socket? = null
    private var inp: java.io.BufferedReader? = null
    private var out: java.io.BufferedWriter? = null
    var cwd = "/"
        private set

    val connected: Boolean get() = sock?.isConnected == true && sock?.isClosed == false

    private fun send(cmd: String) {
        out?.write(cmd)
        out?.write("\r\n")
        out?.flush()
    }

    /** Reads one full reply (handles multi-line replies). Returns code and text. */
    private fun read(): Pair<Int, String> {
        val r = inp ?: throw java.io.IOException("Not connected")
        val first = r.readLine() ?: throw java.io.IOException("Connection closed")
        val code = first.take(3).toIntOrNull() ?: throw java.io.IOException("Bad reply: $first")
        val sb = StringBuilder(first)
        if (first.length > 3 && first[3] == '-') {
            while (true) {
                val l = r.readLine() ?: break
                sb.append('\n').append(l)
                if (l.startsWith("$code ")) break
            }
        }
        return code to sb.toString()
    }

    private fun cmd(c: String): Pair<Int, String> {
        send(c)
        return read()
    }

    private fun expect(c: String, vararg ok: Int): String {
        val (code, text) = cmd(c)
        if (code !in ok) throw java.io.IOException(text.removePrefix("$code ").removePrefix("$code-").ifBlank { "Error $code" })
        return text
    }

    fun connect(host: String, port: Int, user: String, pass: String) {
        close()
        val s = Socket()
        s.connect(InetSocketAddress(host, port), 10_000)
        s.soTimeout = 30_000
        sock = s
        inp = s.getInputStream().bufferedReader(Charsets.UTF_8)
        out = s.getOutputStream().bufferedWriter(Charsets.UTF_8)
        val hello = read()
        if (hello.first != 220) throw java.io.IOException(hello.second)
        val u = cmd("USER $user")
        if (u.first == 331) {
            val p = cmd("PASS $pass")
            if (p.first != 230) throw java.io.IOException("Login failed")
        } else if (u.first != 230) {
            throw java.io.IOException("Login failed")
        }
        cmd("TYPE I")
        cmd("OPTS UTF8 ON")
        val pwd = cmd("PWD")
        cwd = Regex("\"(.*)\"").find(pwd.second)?.groupValues?.get(1) ?: "/"
    }

    fun close() {
        try { send("QUIT") } catch (_: Exception) {}
        try { sock?.close() } catch (_: Exception) {}
        sock = null
        inp = null
        out = null
    }

    /** Opens a passive data connection. The caller reads or writes, then closes it and calls finish(). */
    private fun openData(command: String): Socket {
        val ep = cmd("EPSV")
        val host = sock?.inetAddress?.hostAddress ?: throw java.io.IOException("Not connected")
        val port: Int
        val target: String
        val m = Regex("\\|\\|\\|(\\d+)\\|").find(ep.second)
        if (ep.first == 229 && m != null) {
            port = m.groupValues[1].toInt()
            target = host
        } else {
            val pv = cmd("PASV")
            val n = Regex("(\\d+),(\\d+),(\\d+),(\\d+),(\\d+),(\\d+)").find(pv.second)
                ?: throw java.io.IOException("Server refused passive mode")
            val g = n.groupValues
            port = g[5].toInt() * 256 + g[6].toInt()
            target = host // ignore the address inside the reply; it is often a private one behind NAT
        }
        val d = Socket()
        d.connect(InetSocketAddress(target, port), 10_000)
        d.soTimeout = 30_000
        send(command)
        val (code, text) = read()
        if (code != 150 && code != 125) {
            d.close()
            throw java.io.IOException(text.removePrefix("$code ").ifBlank { "Error $code" })
        }
        return d
    }

    private fun finish() {
        val (code, text) = read()
        if (code != 226 && code != 250) throw java.io.IOException(text.removePrefix("$code ").ifBlank { "Transfer failed" })
    }

    fun list(path: String = cwd): List<RemoteItem> {
        expect("CWD ${quote(path)}", 250)
        cwd = Regex("\"(.*)\"").find(cmd("PWD").second)?.groupValues?.get(1) ?: path
        val d = openData("LIST")
        val lines = try {
            d.getInputStream().bufferedReader(Charsets.UTF_8).readLines()
        } finally {
            try { d.close() } catch (_: Exception) {}
        }
        finish()
        return lines.mapNotNull { parse(it) }
            .filter { it.name != "." && it.name != ".." }
            .sortedWith(compareBy({ !it.isDir }, { it.name.lowercase() }))
    }

    private fun parse(line: String): RemoteItem? {
        // Unix style: drwxr-xr-x 2 user group 4096 Jan 01 12:00 name
        val m = Regex("^([\\-dlrwxsStT]{10})\\s+\\d+\\s+\\S+\\s+\\S+\\s+(\\d+)\\s+(\\w{3}\\s+\\d+\\s+[\\d:]+)\\s+(.+)$").find(line.trim())
        if (m != null) {
            val g = m.groupValues
            var name = g[4]
            if (g[1][0] == 'l') name = name.substringBefore(" -> ")
            return RemoteItem(name, g[1][0] == 'd' || g[1][0] == 'l', g[2].toLongOrNull() ?: 0L, g[3])
        }
        // DOS style: 01-01-26 12:00PM <DIR> name
        val d = Regex("^(\\d\\d-\\d\\d-\\d\\d\\d?\\d?\\s+\\d\\d:\\d\\d[AP]M)\\s+(<DIR>|\\d+)\\s+(.+)$").find(line.trim())
        if (d != null) {
            val g = d.groupValues
            return RemoteItem(g[3], g[2] == "<DIR>", g[2].toLongOrNull() ?: 0L, g[1])
        }
        return null
    }

    private fun quote(path: String) = path

    fun download(name: String, target: File, onProgress: (Long) -> Unit) {
        val d = openData("RETR ${quote(name)}")
        try {
            target.outputStream().use { o -> copy(d.getInputStream(), o, onProgress) }
        } finally {
            try { d.close() } catch (_: Exception) {}
        }
        finish()
    }

    fun upload(name: String, source: InputStream, onProgress: (Long) -> Unit) {
        val d = openData("STOR ${quote(name)}")
        try {
            source.use { i -> copy(i, d.getOutputStream(), onProgress) }
            d.getOutputStream().flush()
        } finally {
            try { d.close() } catch (_: Exception) {}
        }
        finish()
    }

    private fun copy(i: InputStream, o: OutputStream, onProgress: (Long) -> Unit) {
        val buf = ByteArray(65536)
        var total = 0L
        while (true) {
            val n = i.read(buf)
            if (n < 0) break
            o.write(buf, 0, n)
            total += n
            onProgress(total)
        }
    }

    fun mkdir(name: String) { expect("MKD ${quote(name)}", 257) }
    fun deleteFile(name: String) { expect("DELE ${quote(name)}", 250) }
    fun deleteDir(name: String) { expect("RMD ${quote(name)}", 250) }

    fun rename(from: String, to: String) {
        expect("RNFR ${quote(from)}", 350)
        expect("RNTO ${quote(to)}", 250)
    }
}
