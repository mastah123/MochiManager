package com.mochi.manager.data

import android.content.Context
import android.media.MediaScannerConnection
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Sorts the loose files of a folder into subfolders by type and/or month. Every move can be undone. */
object AutoOrganize {
    enum class Mode(val label: String) { TYPE("By type"), MONTH("By month"), BOTH("Type, then month") }

    class Move(val from: File, val to: File)

    private val kinds = listOf(
        "Pictures" to setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic", "heif"),
        "Videos" to setOf("mp4", "mkv", "avi", "mov", "3gp", "webm", "m4v"),
        "Audio" to setOf("mp3", "m4a", "wav", "flac", "ogg", "aac", "opus"),
        "Documents" to setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "epub", "csv", "odt"),
        "Archives" to setOf("zip", "rar", "7z", "tar", "gz", "tgz"),
        "Installers" to setOf("apk", "xapk", "apks"),
    )

    fun typeOf(f: File): String {
        val e = f.extension.lowercase()
        return kinds.firstOrNull { e in it.second }?.first ?: "Other"
    }

    private fun month(f: File): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(f.lastModified()))

    /** What would move, without touching anything. Only the files directly in [dir]. */
    fun plan(dir: File, mode: Mode): List<Move> {
        val files = dir.listFiles()?.filter { it.isFile && !it.name.startsWith(".") }.orEmpty()
        return files.map { f ->
            val sub = when (mode) {
                Mode.TYPE -> typeOf(f)
                Mode.MONTH -> month(f)
                Mode.BOTH -> typeOf(f) + File.separator + month(f)
            }
            Move(f, File(File(dir, sub), f.name))
        }.sortedBy { it.to.path }
    }

    private fun free(dest: File): File {
        if (!dest.exists()) return dest
        val stem = dest.nameWithoutExtension
        val ext = if (dest.extension.isEmpty()) "" else "." + dest.extension
        var n = 1
        var f = File(dest.parentFile, "$stem ($n)$ext")
        while (f.exists()) { n++; f = File(dest.parentFile, "$stem ($n)$ext") }
        return f
    }

    private fun move(from: File, to: File): Boolean = try {
        to.parentFile?.mkdirs()
        if (!from.renameTo(to)) {
            from.copyTo(to, overwrite = false)
            if (!from.delete()) { to.delete(); false } else true
        } else true
    } catch (_: Exception) {
        to.delete()
        false
    }

    /** Does the moves. Returns the ones that worked, with their final names. */
    fun run(ctx: Context, moves: List<Move>): List<Move> {
        val done = ArrayList<Move>()
        for (m in moves) {
            val dest = free(m.to)
            if (move(m.from, dest)) done.add(Move(m.from, dest))
        }
        if (done.isNotEmpty()) {
            MediaScannerConnection.scanFile(ctx, (done.map { it.from.path } + done.map { it.to.path }).toTypedArray(), null, null)
            ActionLog.add(LogKind.ACTION, "Organized ${done.size} files in ${done[0].from.parentFile?.name ?: ""}", done[0].from.parent)
        }
        return done
    }

    /** Puts the files back where they were. Returns how many went back. */
    fun undo(ctx: Context, done: List<Move>): Int {
        var n = 0
        val folders = HashSet<File>()
        for (m in done.reversed()) {
            if (!m.to.exists()) continue
            if (move(m.to, free(m.from))) { n++; m.to.parentFile?.let { folders.add(it) } }
        }
        // Remove the folders we made if they are empty now.
        folders.sortedByDescending { it.path.length }.forEach { d ->
            var cur: File? = d
            val top = done.firstOrNull()?.from?.parentFile
            while (cur != null && cur != top && cur.list()?.isEmpty() == true) { cur.delete(); cur = cur.parentFile }
        }
        MediaScannerConnection.scanFile(ctx, (done.map { it.from.path } + done.map { it.to.path }).toTypedArray(), null, null)
        return n
    }
}

/** Two folders picked in the selection bar, waiting to be shown in Folder Compare. */
object FolderPrefill {
    var a by mutableStateOf<String?>(null)
    var b by mutableStateOf<String?>(null)
    var stamp by mutableStateOf(0)

    fun set(x: String, y: String) {
        a = x; b = y; stamp++
    }
}
