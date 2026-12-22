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
import com.mochi.manager.data.PcServer

/** Keeps View on PC running with a notification while the app is closed. */
class PcService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "View on PC", NotificationManager.IMPORTANCE_LOW))
        if (intent?.action == ACTION_STOP) {
            PcServer.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (PcServer.pageHtml.isEmpty()) {
            PcServer.pageHtml = try { assets.open("pc.html").bufferedReader().readText() } catch (_: Exception) { "" }
        }
        com.mochi.manager.data.ActionLog.init(filesDir)
        val started = PcServer.start()
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, PcService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle("View on PC is on")
            .setContentText(if (started) PcServer.address else (PcServer.error ?: "Couldn't start"))
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .build()
        startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (!started) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        PcServer.stop()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "pc"
        private const val NOTIFICATION_ID = 8
        const val ACTION_STOP = "com.mochi.manager.PC_STOP"

        fun start(context: Context, roots: List<String>) {
            PcServer.roots = roots
            context.startForegroundService(Intent(context, PcService::class.java))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, PcService::class.java).setAction(ACTION_STOP))
        }
    }
}
