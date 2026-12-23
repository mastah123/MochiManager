package com.mochi.manager

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import com.mochi.manager.data.NetServers
import com.mochi.manager.data.ServerPrefs

/** Keeps the network servers (FTP, later WebDAV and HTTP) running while the app is closed. */
class NetService : Service() {
    private var lock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Network servers", NotificationManager.IMPORTANCE_LOW))
        com.mochi.manager.data.ActionLog.init(filesDir)
        val kind = intent?.getStringExtra(EXTRA_KIND)
        when (intent?.action) {
            ACTION_STOP_ALL -> NetServers.all.values.forEach { it.stop() }
            ACTION_STOP_ONE -> if (kind != null) NetServers.all[kind]?.stop()
            else -> if (kind != null) {
                val server = NetServers.all[kind]
                if (server != null) {
                    server.start(ServerPrefs(this, kind, NetServers.defaultPort(kind)).cfg)
                }
            }
        }
        val active = NetServers.all.values.filter { it.running }
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this, 2, Intent(this, NetService::class.java).setAction(ACTION_STOP_ALL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle("Network server is on")
            .setContentText(if (active.isEmpty()) "Stopping" else active.joinToString("   ") { it.address })
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .build()
        startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (active.isEmpty()) {
            releaseLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        } else if (lock?.isHeld != true) {
            lock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mochi:net")
            lock?.acquire()
        }
        return START_NOT_STICKY
    }

    private fun releaseLock() {
        try { if (lock?.isHeld == true) lock?.release() } catch (_: Exception) {}
        lock = null
    }

    override fun onDestroy() {
        NetServers.all.values.forEach { it.stop() }
        releaseLock()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "net"
        private const val NOTIFICATION_ID = 9
        private const val EXTRA_KIND = "kind"
        const val ACTION_STOP_ALL = "com.mochi.manager.NET_STOP_ALL"
        const val ACTION_STOP_ONE = "com.mochi.manager.NET_STOP_ONE"

        fun start(context: Context, kind: String) {
            context.startForegroundService(Intent(context, NetService::class.java).putExtra(EXTRA_KIND, kind))
        }

        fun stop(context: Context, kind: String) {
            context.startService(
                Intent(context, NetService::class.java).setAction(ACTION_STOP_ONE).putExtra(EXTRA_KIND, kind),
            )
        }
    }
}
