package com.mochi.manager.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Checks a list of hosts now and then and posts a notification when one goes down or comes back.
 * It lives for as long as the app process does, so it keeps going while another tab is open.
 */
object Watcher {
    class Entry(val host: String, val port: Int?) {
        var up by mutableStateOf<Boolean?>(null)
        var ms by mutableIntStateOf(-1)
        var changedAt by mutableLongStateOf(0L)
        val label get() = if (port == null) host else "$host:$port"
    }

    val entries = mutableStateListOf<Entry>()
    var running by mutableStateOf(false)
        private set
    var intervalSec by mutableIntStateOf(60)
    @Volatile private var gen = 0
    private var loaded = false
    private const val CHANNEL = "watcher"

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val p = ctx.applicationContext.getSharedPreferences("watcher", Context.MODE_PRIVATE)
        intervalSec = p.getInt("interval", 60)
        p.getStringSet("hosts", emptySet())!!.sorted().forEach {
            val port = it.substringAfter('|').toIntOrNull()
            entries.add(Entry(it.substringBefore('|'), port))
        }
    }

    private fun save(ctx: Context) {
        ctx.applicationContext.getSharedPreferences("watcher", Context.MODE_PRIVATE).edit()
            .putStringSet("hosts", entries.map { "${it.host}|${it.port ?: ""}" }.toSet())
            .putInt("interval", intervalSec).apply()
    }

    fun add(ctx: Context, host: String, port: Int?) {
        if (entries.none { it.host == host && it.port == port }) entries.add(Entry(host, port))
        save(ctx)
    }

    fun remove(ctx: Context, e: Entry) {
        entries.remove(e)
        save(ctx)
    }

    fun setInterval(ctx: Context, sec: Int) {
        intervalSec = sec
        save(ctx)
    }

    /** Returns the answer time in ms, or -1 when there is no answer. */
    private fun check(e: Entry): Int {
        val t0 = System.nanoTime()
        return try {
            if (e.port != null) {
                Socket().use { it.connect(InetSocketAddress(e.host, e.port), 3000) }
            } else {
                val p = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "3", e.host).redirectErrorStream(true).start()
                val text = p.inputStream.bufferedReader().readText()
                p.waitFor()
                if (!text.contains("bytes from")) return -1
            }
            ((System.nanoTime() - t0) / 1_000_000).toInt()
        } catch (_: Exception) {
            -1
        }
    }

    fun start(ctx: Context) {
        if (running) return
        val app = ctx.applicationContext
        val mine = ++gen
        running = true
        Thread {
            while (gen == mine) {
                for (e in entries.toList()) {
                    if (gen != mine) break
                    val ms = check(e)
                    val now = ms >= 0
                    val before = e.up
                    e.ms = ms
                    if (before != now) {
                        e.up = now
                        e.changedAt = System.currentTimeMillis()
                        if (!now) notify(app, e, "is down")
                        else if (before == false) notify(app, e, "is back up")
                    }
                }
                var waited = 0
                while (gen == mine && waited < intervalSec * 2) {
                    Thread.sleep(500)
                    waited++
                }
            }
        }.start()
    }

    fun stop() {
        gen++
        running = false
    }

    private fun notify(ctx: Context, e: Entry, what: String) {
        try {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Watcher", NotificationManager.IMPORTANCE_DEFAULT))
            val n = android.app.Notification.Builder(ctx, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_notify_error)
                .setContentTitle("MochiManager Watcher")
                .setContentText("${e.label} $what")
                .setAutoCancel(true)
                .build()
            nm.notify(e.label.hashCode(), n)
        } catch (_: Exception) {
        }
    }
}
