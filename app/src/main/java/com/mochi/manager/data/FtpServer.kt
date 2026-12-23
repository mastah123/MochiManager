package com.mochi.manager.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.concurrent.thread

/** A small FTP server (passive and active mode, no TLS) that shares one folder. */
object FtpServer : NetServer {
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
            address = "ftp://$ip:${cfg.port}"
            thread(name = "ftp-accept", isDaemon = true) {
                while (!ss.isClosed) {
                    val s = try { ss.accept() } catch (_: Exception) { break }
                    sessions.add(s)
                    try {
                        pool?.execute {
                            FtpSession(s, cfg).run()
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

/** One connected FTP client. */
private class FtpSession(private val sock: Socket, private val c: ServerConfig) {
    private val root = File(c.root).canonicalFile
    private var cwd = "/"
    private var user = ""
    private var authed = false
    private var failures = 0
    private var renameFrom: File? = null
    private var rest = 0L
    private var pasv: ServerSocket? = null
    private var portTarget: InetSocketAddress? = null
    private val out = sock.getOutputStream().bufferedWriter(Charsets.UTF_8)
    private val inp = sock.getInputStream().bufferedReader(Charsets.UTF_8)

    fun run() {
        try {
            sock.soTimeout = 300_000
            reply("220 MochiManager FTP ready")
            while (true) {
                val line = inp.readLine() ?: break
                val sp = line.indexOf(' ')
                val cmd = (if (sp < 0) line else line.substring(0, sp)).uppercase()
                val arg = if (sp < 0) "" else line.substring(sp + 1).trim()
                if (!handle(cmd, arg)) break
            }
        } catch (_: Exception) {
        } finally {
            closePasv()
            try { sock.close() } catch (_: Exception) {}
        }
    }

    private fun reply(text: String) {
        out.write(text)
        out.write("\r\n")
        out.flush()
    }

    private fun resolve(arg: String): File? {
        val base = if (arg.startsWith("/")) arg else "$cwd/$arg"
        val f = try { File(root, base).canonicalFile } catch (_: Exception) { return null }
        return if (f.path == root.path || f.path.startsWith(root.path + File.separator)) f else null
    }

    private fun virtual(f: File): String =
        if (f.path == root.path) "/" else "/" + f.path.removePrefix(root.path + File.separator)

    private fun closePasv() {
        try { pasv?.close() } catch (_: Exception) {}
        pasv = null
    }

    private fun login(pass: String) {
        val ok = if (!c.passwordOn) {
            true
        } else {
            user == c.user && MessageDigest.isEqual(pass.toByteArray(), c.password.toByteArray())
        }
        if (ok) {
            authed = true
            reply("230 Logged in")
        } else {
            failures++
            try { Thread.sleep(1000) } catch (_: InterruptedException) {}
            reply("530 Login incorrect")
        }
    }

    private fun openData(): Socket? {
        try {
            val p = pasv
            if (p != null) {
                val s = p.accept()
                closePasv()
                if (s.inetAddress != sock.inetAddress) {
                    s.close()
                    return null
                }
                return s
            }
            val t = portTarget ?: return null
            val s = Socket()
            s.connect(t, 10_000)
            return s
        } catch (_: Exception) {
            return null
        }
    }

    private fun transfer(block: (Socket) -> Unit) {
        reply("150 Opening data connection")
        val d = openData()
        if (d == null) {
            reply("425 Can't open data connection")
            return
        }
        try {
            d.soTimeout = 60_000
            block(d)
            reply("226 Transfer complete")
        } catch (_: Exception) {
            reply("426 Transfer aborted")
        } finally {
            try { d.close() } catch (_: Exception) {}
        }
    }

    private fun listLine(f: File): String {
        val old = System.currentTimeMillis() - f.lastModified() > 180L * 24 * 3600 * 1000
        val date = SimpleDateFormat(if (old) "MMM dd  yyyy" else "MMM dd HH:mm", Locale.US).format(Date(f.lastModified()))
        val perm = if (f.isDirectory) "drwxr-xr-x" else "-rw-r--r--"
        val size = if (f.isDirectory) 4096L else f.length()
        return "$perm 1 mochi mochi $size $date ${f.name}"
    }

    private fun handle(cmd: String, arg: String): Boolean {
        when (cmd) {
            "USER" -> { user = arg; authed = false; reply("331 Password required"); return true }
            "PASS" -> { login(arg); return failures < 5 }
            "QUIT" -> { reply("221 Bye"); return false }
            "FEAT" -> { reply("211-Features:\r\n UTF8\r\n SIZE\r\n MDTM\r\n REST STREAM\r\n EPSV\r\n211 End"); return true }
            "SYST" -> { reply("215 UNIX Type: L8"); return true }
            "OPTS", "NOOP" -> { reply("200 OK"); return true }
        }
        if (!authed) {
            reply("530 Please log in first")
            return true
        }
        when (cmd) {
            "PWD", "XPWD" -> reply("257 \"$cwd\" is the current directory")
            "CWD", "XCWD", "CDUP", "XCUP" -> {
                val f = resolve(if (cmd.endsWith("UP")) ".." else arg)
                if (f != null && f.isDirectory) {
                    cwd = virtual(f)
                    reply("250 OK")
                } else {
                    reply("550 No such folder")
                }
            }
            "TYPE", "MODE", "STRU" -> reply("200 OK")
            "PASV", "EPSV" -> {
                closePasv()
                portTarget = null
                val local = sock.localAddress
                if (local !is Inet4Address) {
                    reply("502 IPv4 only")
                } else {
                    val ss = ServerSocket(0, 1, local)
                    ss.soTimeout = 30_000
                    pasv = ss
                    val port = ss.localPort
                    if (cmd == "EPSV") {
                        reply("229 Entering Extended Passive Mode (|||$port|)")
                    } else {
                        val ip = local.address.joinToString(",") { (it.toInt() and 0xFF).toString() }
                        reply("227 Entering Passive Mode ($ip,${port shr 8},${port and 255})")
                    }
                }
            }
            "PORT" -> {
                val n = arg.split(",").mapNotNull { it.trim().toIntOrNull() }
                if (n.size != 6) {
                    reply("501 Bad PORT")
                } else {
                    val ip = "${n[0]}.${n[1]}.${n[2]}.${n[3]}"
                    if (ip != sock.inetAddress.hostAddress) {
                        reply("504 Only your own address is allowed")
                    } else {
                        closePasv()
                        portTarget = InetSocketAddress(ip, n[4] * 256 + n[5])
                        reply("200 OK")
                    }
                }
            }
            "LIST", "NLST" -> {
                val a = arg.split(" ").filter { it.isNotEmpty() && !it.startsWith("-") }.joinToString(" ")
                val f = if (a.isEmpty()) resolve(cwd) else resolve(a)
                if (f == null || !f.exists()) {
                    reply("550 No such file or folder")
                } else {
                    transfer { d ->
                        val w = d.getOutputStream().bufferedWriter(Charsets.UTF_8)
                        val items = if (f.isDirectory) {
                            f.listFiles()?.sortedBy { it.name.lowercase() } ?: emptyList()
                        } else {
                            listOf(f)
                        }
                        items.forEach {
                            w.write(if (cmd == "LIST") listLine(it) else it.name)
                            w.write("\r\n")
                        }
                        w.flush()
                    }
                }
            }
            "RETR" -> {
                val f = resolve(arg)
                if (f == null || !f.isFile) {
                    reply("550 No such file")
                } else {
                    val skip = rest
                    rest = 0
                    transfer { d ->
                        RandomAccessFile(f, "r").use { raf ->
                            raf.seek(skip)
                            val o = d.getOutputStream()
                            val buf = ByteArray(65536)
                            while (true) {
                                val n = raf.read(buf)
                                if (n < 0) break
                                o.write(buf, 0, n)
                            }
                            o.flush()
                        }
                    }
                }
            }
            "STOR", "APPE" -> {
                val f = resolve(arg)
                if (f == null || f.parentFile?.isDirectory != true || f.isDirectory) {
                    reply("550 Can't write there")
                } else if (f.exists() && !c.canEdit) {
                    reply("550 Permission denied (edit file is off)")
                } else if (!f.exists() && !c.canUpload) {
                    reply("550 Permission denied (upload is off)")
                } else {
                    rest = 0
                    transfer { d ->
                        FileOutputStream(f, cmd == "APPE").use { o ->
                            val i = d.getInputStream()
                            val buf = ByteArray(65536)
                            while (true) {
                                val n = i.read(buf)
                                if (n < 0) break
                                o.write(buf, 0, n)
                            }
                        }
                    }
                    ActionLog.add(LogKind.RECEIVED, "FTP upload: ${f.name}", f.path)
                }
            }
            "DELE" -> {
                val f = resolve(arg)
                if (!c.canDelete) {
                    reply("550 Permission denied (delete is off)")
                } else if (f == null || !f.isFile) {
                    reply("550 No such file")
                } else if (f.delete()) {
                    ActionLog.add(LogKind.ACTION, "FTP deleted ${f.name}", f.parent)
                    reply("250 Deleted")
                } else {
                    reply("550 Couldn't delete")
                }
            }
            "RMD", "XRMD" -> {
                val f = resolve(arg)
                if (!c.canDelete) {
                    reply("550 Permission denied (delete is off)")
                } else if (f == null || !f.isDirectory || f.path == root.path) {
                    reply("550 No such folder")
                } else if (f.delete()) {
                    ActionLog.add(LogKind.ACTION, "FTP deleted folder ${f.name}", f.parent)
                    reply("250 Deleted")
                } else {
                    reply("550 Folder isn't empty")
                }
            }
            "MKD", "XMKD" -> {
                val f = resolve(arg)
                if (!c.canCreateFolder) {
                    reply("550 Permission denied (create folder is off)")
                } else if (f == null || f.exists() || !f.mkdir()) {
                    reply("550 Couldn't create folder")
                } else {
                    ActionLog.add(LogKind.ACTION, "FTP created folder ${f.name}", f.path)
                    reply("257 \"${virtual(f)}\" created")
                }
            }
            "RNFR" -> {
                val f = resolve(arg)
                if (!c.canRename) {
                    reply("550 Permission denied (rename is off)")
                } else if (f == null || !f.exists() || f.path == root.path) {
                    reply("550 No such file")
                } else {
                    renameFrom = f
                    reply("350 Ready for the new name")
                }
            }
            "RNTO" -> {
                val from = renameFrom
                renameFrom = null
                val t = resolve(arg)
                if (from == null) {
                    reply("503 Send RNFR first")
                } else if (t == null || t.exists() || !from.renameTo(t)) {
                    reply("550 Couldn't rename")
                } else {
                    ActionLog.add(LogKind.ACTION, "FTP renamed ${from.name} to ${t.name}", t.path)
                    reply("250 Renamed")
                }
            }
            "SIZE" -> {
                val f = resolve(arg)
                if (f != null && f.isFile) reply("213 ${f.length()}") else reply("550 No such file")
            }
            "MDTM" -> {
                val f = resolve(arg)
                if (f != null && f.exists()) {
                    val fmt = SimpleDateFormat("yyyyMMddHHmmss", Locale.US)
                    fmt.timeZone = TimeZone.getTimeZone("UTC")
                    reply("213 ${fmt.format(Date(f.lastModified()))}")
                } else {
                    reply("550 No such file")
                }
            }
            "REST" -> {
                rest = arg.toLongOrNull() ?: 0L
                reply("350 Restarting at $rest")
            }
            "ABOR" -> reply("226 OK")
            else -> reply("502 Command not implemented")
        }
        return true
    }
}
