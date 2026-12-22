package com.mochi.manager

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.IBinder
import com.mochi.manager.data.PlayerHub

/** Keeps the music going with a notification and lock-screen controls. */
class MusicService : Service() {
    private var session: MediaSession? = null
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            PlayerHub.pause()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Music", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
        )
        session = MediaSession(this, "MochiManager").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = PlayerHub.resume()
                override fun onPause() = PlayerHub.pause()
                override fun onSkipToNext() = PlayerHub.next()
                override fun onSkipToPrevious() = PlayerHub.previous()
                override fun onStop() = PlayerHub.stop()
            })
            isActive = true
        }
        registerReceiver(noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> PlayerHub.toggle()
            ACTION_NEXT -> PlayerHub.next()
            ACTION_PREVIOUS -> PlayerHub.previous()
            ACTION_STOP -> PlayerHub.stop()
        }
        if (!PlayerHub.loaded) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        refreshSession()
        startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        // Paused: let the notification be swiped away, and stop counting as a foreground service.
        if (!PlayerHub.playing) stopForeground(STOP_FOREGROUND_DETACH)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        try { unregisterReceiver(noisy) } catch (_: Exception) { }
        session?.release()
        session = null
        super.onDestroy()
    }

    private fun refreshSession() {
        val s = session ?: return
        s.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, PlayerHub.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, PlayerHub.artist)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, PlayerHub.duration().toLong())
                .build(),
        )
        s.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_STOP,
                )
                .setState(
                    if (PlayerHub.playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    PlayerHub.position().toLong(),
                    1f,
                )
                .build(),
        )
    }

    private fun action(icon: Int, label: String, action: String): Notification.Action =
        Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(this, icon),
            label,
            PendingIntent.getService(
                this, action.hashCode(),
                Intent(this, MusicService::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        ).build()

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(PlayerHub.title)
            .setContentText(PlayerHub.artist)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setDeleteIntent(
                PendingIntent.getService(
                    this, 99,
                    Intent(this, MusicService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .addAction(action(android.R.drawable.ic_media_previous, "Previous", ACTION_PREVIOUS))
            .addAction(
                if (PlayerHub.playing) action(android.R.drawable.ic_media_pause, "Pause", ACTION_TOGGLE)
                else action(android.R.drawable.ic_media_play, "Play", ACTION_TOGGLE),
            )
            .addAction(action(android.R.drawable.ic_media_next, "Next", ACTION_NEXT))
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(session?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2),
            )
        return builder.build()
    }

    companion object {
        private const val CHANNEL = "music"
        private const val NOTIFICATION_ID = 7
        const val ACTION_TOGGLE = "com.mochi.manager.TOGGLE"
        const val ACTION_NEXT = "com.mochi.manager.NEXT"
        const val ACTION_PREVIOUS = "com.mochi.manager.PREVIOUS"
        const val ACTION_STOP = "com.mochi.manager.STOP"

        /** Called by the player whenever the song or play state changes. */
        fun update(context: Context) {
            val intent = Intent(context, MusicService::class.java)
            try {
                if (PlayerHub.loaded) context.startForegroundService(intent) else context.stopService(intent)
            } catch (_: Exception) {
                // Not allowed to start from the background; the in-app strip still works.
            }
        }
    }
}
