package com.mochi.manager.data

import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.URL
import java.security.cert.X509Certificate
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import javax.net.ssl.HttpsURLConnection

/** The small network tools. Each one blocks, so call it from a background thread. */
object NetTools {
    val portNames = mapOf(
        21 to "FTP", 22 to "SSH", 23 to "Telnet", 25 to "SMTP", 53 to "DNS", 80 to "HTTP", 110 to "POP3",
        111 to "RPC", 135 to "RPC", 139 to "NetBIOS", 143 to "IMAP", 443 to "HTTPS", 445 to "SMB",
        465 to "SMTPS", 587 to "SMTP", 993 to "IMAPS", 995 to "POP3S", 1433 to "SQL Server",
        1723 to "PPTP", 2121 to "FTP (MochiManager)", 3306 to "MySQL", 3389 to "Remote Desktop",
        5432 to "PostgreSQL", 5900 to "VNC", 8000 to "HTTP", 8080 to "HTTP", 8081 to "WebDAV (MochiManager)",
        8443 to "HTTPS", 9100 to "Printer",
    )
    val commonPorts: List<Int> = portNames.keys.sorted()

    private val hostRegex = Regex("[A-Za-z0-9][A-Za-z0-9.-]{0,252}")
    private val ipRegex = Regex("(\\d{1,3}\\.){3}\\d{1,3}")

    fun validHost(h: String) = hostRegex.matches(h)

    fun resolveV4(host: String): String? = try {
        InetAddress.getAllByName(host).firstOrNull { it is Inet4Address }?.hostAddress
    } catch (_: Exception) {
        null
    }

    // ---- Traceroute (uses the phone's ping with a small TTL, one hop at a time)

    fun traceroute(host: String, active: () -> Boolean, emit: (String) -> Unit) {
        if (!validHost(host)) return emit("Enter a valid host name or IP address.")
        val ip = resolveV4(host) ?: return emit("Can't find $host")
        emit("Tracing the way to $host ($ip), up to 30 hops")
        for (ttl in 1..30) {
            if (!active()) return emit("Stopped")
            try {
                val t0 = System.nanoTime()
                val p = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", "-t", ttl.toString(), ip)
                    .redirectErrorStream(true).start()
                val text = p.inputStream.bufferedReader().readText()
                p.waitFor()
                val wall = (System.nanoTime() - t0) / 1_000_000
                val reached = Regex("bytes from ([0-9.]+).*?time=([0-9.]+) ms").find(text)
                if (reached != null) {
                    emit("$ttl   ${reached.groupValues[1]}   ${reached.groupValues[2]} ms")
                    return emit("Reached $host")
                }
                val hop = Regex("[Ff]rom ([0-9.]+)").find(text)
                if (hop != null && (text.contains("exceeded", true) || text.contains("TTL", true))) {
                    emit("$ttl   ${hop.groupValues[1]}   ~$wall ms")
                } else {
                    emit("$ttl   *  *  *")
                }
            } catch (e: Exception) {
                return emit("Ping isn't available on this phone.")
            }
        }
        emit("Gave up after 30 hops")
    }

    // ---- Port scanner

    fun isOpen(ip: String, port: Int, timeoutMs: Int = 700): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(ip, port), timeoutMs); true }
    } catch (_: Exception) {
        false
    }

    fun portScan(host: String, ports: List<Int>, active: () -> Boolean, emit: (String) -> Unit) {
        if (!validHost(host)) return emit("Enter a valid host name or IP address.")
        val ip = resolveV4(host) ?: return emit("Can't find $host")
        emit("Scanning $ip: ${ports.size} ports" + if (ports.size > 2000) " (this can take a while)" else "")
        var open = 0
        var done = 0
        val pool = Executors.newFixedThreadPool(100)
        try {
            for (batch in ports.chunked(200)) {
                if (!active()) {
                    emit("Stopped")
                    break
                }
                val jobs = batch.map { p -> pool.submit(Callable { p to isOpen(ip, p) }) }
                for (j in jobs) {
                    val (p, ok) = j.get()
                    done++
                    if (ok) {
                        open++
                        emit("$p open  ${portNames[p] ?: ""}")
                    }
                }
            }
        } finally {
            pool.shutdownNow()
        }
        emit("Checked $done ports, $open open")
    }

    // ---- DNS lookup

    fun dns(input: String, emit: (String) -> Unit) {
        val q = input.trim()
        if (q.isEmpty()) return emit("Type a name or an IP address.")
        try {
            if (ipRegex.matches(q)) {
                val name = InetAddress.getByName(q).canonicalHostName
                emit(if (name == q) "No name found for $q" else "$q  =>  $name")
            } else {
                if (!validHost(q)) return emit("That isn't a valid host name.")
                val all = InetAddress.getAllByName(q)
                emit("$q has ${all.size} address${if (all.size == 1) "" else "es"}:")
                all.forEach { emit((if (it is Inet4Address) "IPv4  " else "IPv6  ") + it.hostAddress) }
            }
        } catch (e: Exception) {
            emit("Couldn't look that up: ${e.message ?: "no answer"}")
        }
    }

    // ---- Website checker

    fun website(input: String, emit: (String) -> Unit) {
        var url = input.trim()
        if (url.isEmpty()) return emit("Type a web address.")
        if (!url.contains("://")) url = "https://$url"
        var hops = 0
        while (hops < 6) {
            val c: HttpURLConnection
            try {
                c = URL(url).openConnection() as HttpURLConnection
            } catch (e: Exception) {
                return emit("That isn't a valid address.")
            }
            try {
                c.instanceFollowRedirects = false
                c.connectTimeout = 10_000
                c.readTimeout = 10_000
                c.setRequestProperty("User-Agent", "MochiManager")
                val t0 = System.nanoTime()
                val code = c.responseCode
                val ms = (System.nanoTime() - t0) / 1_000_000
                emit(url)
                emit("  $code ${c.responseMessage ?: ""}   $ms ms")
                for (k in listOf("Server", "Content-Type", "Content-Length", "Content-Encoding", "Cache-Control", "Location")) {
                    c.getHeaderField(k)?.let { emit("  $k: $it") }
                }
                if (c is HttpsURLConnection) {
                    try {
                        val cert = c.serverCertificates.firstOrNull() as? X509Certificate
                        if (cert != null) {
                            val days = (cert.notAfter.time - System.currentTimeMillis()) / 86_400_000L
                            emit("  Certificate for: ${cert.subjectX500Principal.name.substringAfter("CN=").substringBefore(',')}")
                            emit("  Issued by: ${cert.issuerX500Principal.name.substringAfter("CN=").substringBefore(',')}")
                            emit("  Expires: ${cert.notAfter}  ($days days left)")
                        }
                    } catch (_: Exception) {
                    }
                }
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location") ?: return emit("  Redirect without a place to go")
                    url = URL(URL(url), loc).toString()
                    hops++
                    emit("  -> redirects")
                    continue
                }
                return
            } catch (e: Exception) {
                return emit("Failed: ${e.message ?: "no answer"}")
            } finally {
                c.disconnect()
            }
        }
        emit("Stopped after 6 redirects")
    }

    // ---- Subnet calculator

    private fun ipToLong(s: String): Long? {
        val p = s.trim().split(".")
        if (p.size != 4) return null
        var v = 0L
        for (x in p) {
            val n = x.toIntOrNull() ?: return null
            if (n !in 0..255) return null
            v = v * 256 + n
        }
        return v
    }

    private fun longToIp(v: Long) = "${(v shr 24) and 255}.${(v shr 16) and 255}.${(v shr 8) and 255}.${v and 255}"

    /** Accepts "192.168.1.10/24", "192.168.1.10 255.255.255.0", or just an IP (treated as /24). */
    fun subnet(input: String): List<Pair<String, String>>? {
        val t = input.trim()
        if (t.isEmpty()) return null
        val ip: Long
        val prefix: Int
        if (t.contains("/")) {
            ip = ipToLong(t.substringBefore("/")) ?: return null
            prefix = t.substringAfter("/").trim().toIntOrNull() ?: return null
        } else if (t.contains(" ")) {
            ip = ipToLong(t.substringBefore(" ")) ?: return null
            val m = ipToLong(t.substringAfter(" ")) ?: return null
            prefix = java.lang.Long.bitCount(m)
            val check = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
            if (check != m) return null
        } else {
            ip = ipToLong(t) ?: return null
            prefix = 24
        }
        if (prefix !in 0..32) return null
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val net = ip and mask
        val bc = net or (mask.inv() and 0xFFFFFFFFL)
        val hosts = when (prefix) {
            32 -> 1L
            31 -> 2L
            else -> (1L shl (32 - prefix)) - 2
        }
        val first = if (prefix >= 31) net else net + 1
        val last = if (prefix >= 31) bc else bc - 1
        return listOf(
            "Address" to longToIp(ip),
            "Prefix" to "/$prefix",
            "Netmask" to longToIp(mask),
            "Wildcard" to longToIp(mask.inv() and 0xFFFFFFFFL),
            "Network" to longToIp(net),
            "Broadcast" to longToIp(bc),
            "First host" to longToIp(first),
            "Last host" to longToIp(last),
            "Usable hosts" to hosts.toString(),
        )
    }

    // ---- Wake-on-LAN

    fun parseMac(s: String): ByteArray? {
        val h = s.trim().replace("-", ":")
        if (!Regex("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}").matches(h)) return null
        return h.split(":").map { it.toInt(16).toByte() }.toByteArray()
    }

    /** Sends the "magic packet" to the whole network and to this Wi-Fi's own broadcast address. */
    fun wake(mac: ByteArray) {
        val packet = ByteArray(6 + 16 * 6)
        for (i in 0 until 6) packet[i] = 0xFF.toByte()
        for (r in 0 until 16) System.arraycopy(mac, 0, packet, 6 + r * 6, 6)
        val targets = ArrayList<String>()
        targets.add("255.255.255.255")
        PcServer.localIp()?.let { ip -> targets.add(ip.substringBeforeLast('.') + ".255") }
        DatagramSocket().use { s ->
            s.broadcast = true
            for (t in targets) {
                for (port in intArrayOf(9, 7)) {
                    s.send(DatagramPacket(packet, packet.size, InetAddress.getByName(t), port))
                }
            }
        }
    }
}
