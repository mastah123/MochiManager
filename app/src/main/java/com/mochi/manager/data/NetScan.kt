package com.mochi.manager.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import java.net.ConnectException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/** Finding other devices on the Wi-Fi: LAN sweep, UPnP (SSDP) and Bonjour (mDNS). */
object NetScan {
    private val probePorts = intArrayOf(80, 443, 445, 22, 139, 8080, 62078, 53)

    /** A host counts as alive when a port answers, or refuses (a refusal still means someone is there). */
    private fun alive(ip: String): Boolean {
        for (p in probePorts) {
            try {
                Socket().use { it.connect(InetSocketAddress(ip, p), 250); return true }
            } catch (e: ConnectException) {
                if (e.message?.contains("refused", true) == true) return true
            } catch (_: Exception) {
            }
        }
        return try { InetAddress.getByName(ip).isReachable(300) } catch (_: Exception) { false }
    }

    fun lanScan(active: () -> Boolean, emit: (String) -> Unit) {
        val me = PcServer.localIp() ?: return emit("Not on Wi-Fi.")
        val base = me.substringBeforeLast('.')
        emit("Scanning $base.1 to $base.254 (this takes about 10 seconds)")
        val pool = Executors.newFixedThreadPool(64)
        val found = ArrayList<Pair<Int, String>>()
        try {
            val jobs = (1..254).map { n ->
                pool.submit(Callable<Pair<Int, String>?> {
                    if (!active()) return@Callable null
                    val ip = "$base.$n"
                    if (ip == me || alive(ip)) {
                        val name = if (ip == me) "this phone" else try {
                            InetAddress.getByName(ip).canonicalHostName.takeIf { it != ip } ?: ""
                        } catch (_: Exception) { "" }
                        n to name
                    } else null
                })
            }
            for (j in jobs) j.get()?.let { found.add(it) }
        } finally {
            pool.shutdownNow()
        }
        if (!active()) return emit("Stopped")
        found.sortedBy { it.first }.forEach { emit("$base.${it.first}   ${it.second}") }
        emit("Found ${found.size} device${if (found.size == 1) "" else "s"}")
        emit("Some phones and PCs hide from scans, so a quiet device may be missing.")
    }

    /** UPnP: ask the network who is there and collect the answers for a few seconds. */
    fun ssdp(seconds: Int, active: () -> Boolean, emit: (String) -> Unit) {
        val msg = "M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: ssdp:all\r\n\r\n"
        val seen = HashSet<String>()
        try {
            DatagramSocket().use { s ->
                s.soTimeout = 500
                val data = msg.toByteArray()
                s.send(DatagramPacket(data, data.size, InetAddress.getByName("239.255.255.250"), 1900))
                val end = System.currentTimeMillis() + seconds * 1000L
                val buf = ByteArray(4096)
                while (System.currentTimeMillis() < end && active()) {
                    val p = DatagramPacket(buf, buf.size)
                    try { s.receive(p) } catch (_: SocketTimeoutException) { continue }
                    val text = String(p.data, 0, p.length)
                    val h = HashMap<String, String>()
                    text.split("\r\n").forEach { l ->
                        val i = l.indexOf(':')
                        if (i > 0) h[l.substring(0, i).trim().uppercase()] = l.substring(i + 1).trim()
                    }
                    val ip = p.address.hostAddress ?: ""
                    val key = ip + (h["USN"] ?: h["LOCATION"] ?: "")
                    if (seen.add(key)) emit("[UPnP] $ip   ${h["SERVER"] ?: ""}   ${h["ST"] ?: ""}")
                }
            }
        } catch (e: Exception) {
            emit("[UPnP] ${e.message ?: "failed"}")
        }
    }
}

/** Bonjour (mDNS) browsing with Android's own service finder. Resolves one service at a time. */
class BonjourScan(context: Context, private val emit: (String) -> Unit) {
    private val nsd = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val listeners = ArrayList<NsdManager.DiscoveryListener>()
    private val queue = ArrayDeque<NsdServiceInfo>()
    private val seen = HashSet<String>()
    private val lock = Any()
    private var resolving = false

    private val types = listOf(
        "_http._tcp", "_https._tcp", "_ipp._tcp", "_printer._tcp", "_smb._tcp", "_airplay._tcp",
        "_googlecast._tcp", "_ssh._tcp", "_ftp._tcp", "_workstation._tcp", "_spotify-connect._tcp", "_hap._tcp",
    )

    fun start() {
        for (t in types) {
            val l = object : NsdManager.DiscoveryListener {
                override fun onServiceFound(si: NsdServiceInfo) {
                    val fresh = synchronized(lock) { seen.add(si.serviceName + si.serviceType) }
                    if (fresh) {
                        synchronized(lock) { queue.addLast(si) }
                        next()
                    }
                }
                override fun onServiceLost(si: NsdServiceInfo) {}
                override fun onDiscoveryStarted(serviceType: String) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            try {
                nsd.discoverServices(t, NsdManager.PROTOCOL_DNS_SD, l)
                listeners.add(l)
            } catch (_: Exception) {
            }
        }
    }

    fun stop() {
        for (l in listeners) try { nsd.stopServiceDiscovery(l) } catch (_: Exception) { }
        listeners.clear()
    }

    private fun next() {
        val si: NsdServiceInfo = synchronized(lock) {
            if (resolving || queue.isEmpty()) return
            resolving = true
            queue.removeFirst()
        }
        try {
            @Suppress("DEPRECATION")
            nsd.resolveService(si, object : NsdManager.ResolveListener {
                override fun onResolveFailed(s: NsdServiceInfo, errorCode: Int) {
                    emit("[Bonjour] ${s.serviceName}   ${s.serviceType}   (no address)")
                    done()
                }
                override fun onServiceResolved(r: NsdServiceInfo) {
                    @Suppress("DEPRECATION")
                    val host = r.host?.hostAddress ?: "?"
                    emit("[Bonjour] ${r.serviceName}   ${r.serviceType}   $host:${r.port}")
                    done()
                }
            })
        } catch (_: Exception) {
            done()
        }
    }

    private fun done() {
        synchronized(lock) { resolving = false }
        next()
    }
}
