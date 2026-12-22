package com.mochi.manager.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.os.PowerManager
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mochi.manager.MusicService
import java.io.File

/**
 * The one music player. Plays files from the folder of the song you tapped,
 * in name order. A foreground service ([MusicService]) shows the notification
 * and lock-screen controls so the music keeps going when the app is closed.
 */
object PlayerHub {
    val audioExt = setOf("mp3", "m4a", "wav", "ogg", "flac", "aac", "opus", "amr", "mid")
    val videoExt = setOf("mp4", "mkv", "3gp", "webm", "avi", "mov", "m4v")

    var loaded by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var title by mutableStateOf("")
        private set
    var artist by mutableStateOf("<unknown>")
        private set

    private var player: MediaPlayer? = null
    private var queue: List<String> = emptyList()
    private var index = -1
    private var app: Context? = null
    private var focusRequest: AudioFocusRequest? = null
    private var resumeAfterFocus = false

    fun isAudio(path: String) = File(path).extension.lowercase() in audioExt
    fun isVideo(path: String) = File(path).extension.lowercase() in videoExt

    fun position(): Int = try { player?.currentPosition ?: 0 } catch (_: Exception) { 0 }
    fun duration(): Int = try { player?.duration ?: 0 } catch (_: Exception) { 0 }

    fun play(context: Context, path: String) {
        app = context.applicationContext
        val dir = File(path).parentFile
        queue = dir?.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in audioExt }
            ?.map { it.path }
            ?.sortedBy { File(it).name.lowercase() }
            ?: listOf(path)
        index = queue.indexOf(path).coerceAtLeast(0)
        start()
    }

    fun toggle() {
        val p = player
        if (p == null) {
            if (index in queue.indices) start()
            return
        }
        if (playing) {
            p.pause(); playing = false
        } else {
            if (requestFocus()) { p.start(); playing = true }
        }
        changed()
    }

    fun pause() { if (playing) toggle() }
    fun resume() { if (!playing) toggle() }

    /** Stops the music and hides the strip and the notification. */
    fun stop() {
        player?.release()
        player = null
        queue = emptyList()
        index = -1
        playing = false
        loaded = false
        abandonFocus()
        changed()
    }

    fun next() = step(1)
    fun previous() = step(-1)

    private fun step(by: Int) {
        if (queue.isEmpty()) return
        index = (index + by + queue.size) % queue.size
        start()
    }

    private fun start() {
        val path = queue.getOrNull(index) ?: return
        val ctx = app ?: return
        player?.release()
        player = null
        title = File(path).nameWithoutExtension
        artist = "<unknown>"
        loaded = true
        if (!requestFocus()) {
            playing = false
            changed()
            return
        }
        try {
            val p = MediaPlayer()
            p.setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK)
            p.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build(),
            )
            p.setDataSource(path)
            p.setOnCompletionListener { if (queue.size > 1) next() else { playing = false; changed() } }
            p.setOnErrorListener { _, _, _ ->
                playing = false
                Toast.makeText(ctx, "Can't play this file", Toast.LENGTH_SHORT).show()
                changed()
                true
            }
            p.prepare()
            p.start()
            player = p
            playing = true
        } catch (e: Exception) {
            playing = false
            Toast.makeText(ctx, "Can't play this file", Toast.LENGTH_SHORT).show()
        }
        changed()
        Thread {
            try {
                val r = MediaMetadataRetriever()
                r.setDataSource(path)
                val t = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                val a = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                r.release()
                if (queue.getOrNull(index) == path) {
                    if (!t.isNullOrBlank()) title = t
                    if (!a.isNullOrBlank()) artist = a
                    changed()
                }
            } catch (_: Exception) {
            }
        }.start()
    }

    private fun changed() {
        app?.let { MusicService.update(it) }
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> { resumeAfterFocus = false; pause() }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> { resumeAfterFocus = playing; pause() }
            AudioManager.AUDIOFOCUS_GAIN -> if (resumeAfterFocus) { resumeAfterFocus = false; resume() }
        }
    }

    private fun requestFocus(): Boolean {
        val am = app?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build(),
            )
            .setOnAudioFocusChangeListener(focusListener)
            .build()
            .also { focusRequest = it }
        return am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        val am = app?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        focusRequest?.let { am.abandonAudioFocusRequest(it) }
    }
}
