package com.mochi.manager.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * The one music player. Plays files from the folder of the song you tapped,
 * in name order. It plays while the app is open; there is no background service.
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

    fun isAudio(path: String) = File(path).extension.lowercase() in audioExt
    fun isVideo(path: String) = File(path).extension.lowercase() in videoExt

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
            p.start(); playing = true
        }
    }

    /** Stops the music and hides the strip. */
    fun stop() {
        player?.release()
        player = null
        queue = emptyList()
        index = -1
        playing = false
        loaded = false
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
        player?.release()
        player = null
        title = File(path).nameWithoutExtension
        artist = "<unknown>"
        loaded = true
        try {
            val p = MediaPlayer()
            p.setDataSource(path)
            p.setOnCompletionListener { if (queue.size > 1) next() else playing = false }
            p.setOnErrorListener { _, _, _ ->
                playing = false
                app?.let { Toast.makeText(it, "Can't play this file", Toast.LENGTH_SHORT).show() }
                true
            }
            p.prepare()
            p.start()
            player = p
            playing = true
        } catch (e: Exception) {
            playing = false
            app?.let { Toast.makeText(it, "Can't play this file", Toast.LENGTH_SHORT).show() }
            return
        }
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
                }
            } catch (_: Exception) {
            }
        }.start()
    }
}
