package com.mochi.manager.data

import android.content.ContentResolver
import android.content.Context
import android.os.Bundle
import android.provider.MediaStore
import java.io.File
import java.util.Calendar

enum class LogKind(val label: String) {
    ACTION("Actions"),
    RECEIVED("Received"),
    NEW("New"),
}

data class LogEntry(val time: Long, val kind: LogKind, val title: String, val path: String?)

/**
 * The Logger's memory. Things done in the app (copy, move, delete, rename, zip, clean) and files that
 * arrive through the Downloader or View on PC are written to a small text file and kept 30 days.
 * "New" files are not stored; they are read from the media database when the Logger opens.
 */
object ActionLog {
    const val KEEP_DAYS = 30
    private const val DAY = 24L * 60 * 60 * 1000
    @Volatile private var dir: File? = null
    private val lock = Any()

    fun init(filesDir: File) {
        dir = filesDir
    }

    fun add(kind: LogKind, title: String, path: String? = null) {
        val d = dir ?: return
        synchronized(lock) {
            try {
                File(d, "actions.log").appendText(
                    "${System.currentTimeMillis()}\t${kind.name}\t${clean(title)}\t${clean(path ?: "")}\n",
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    private fun clearedAt(d: File): Long =
        try { File(d, "log_cleared").readText().trim().toLong() } catch (_: Exception) { 0L }

    /** Stored entries from the last 30 days, newest first. Older lines are dropped from the file. */
    fun stored(): List<LogEntry> {
        val d = dir ?: return emptyList()
        synchronized(lock) {
            val file = File(d, "actions.log")
            if (!file.isFile) return emptyList()
            val cutoff = System.currentTimeMillis() - KEEP_DAYS * DAY
            val lines = try { file.readLines() } catch (_: Exception) { return emptyList() }
            val kept = ArrayList<LogEntry>()
            for (line in lines) {
                val p = line.split('\t')
                val time = p.getOrNull(0)?.toLongOrNull() ?: continue
                if (time < cutoff) continue
                val kind = LogKind.entries.firstOrNull { it.name == p.getOrNull(1) } ?: continue
                kept.add(LogEntry(time, kind, p.getOrNull(2).orEmpty(), p.getOrNull(3)?.ifEmpty { null }))
            }
            if (kept.size < lines.size) {
                try {
                    file.writeText(kept.joinToString("") { "${it.time}\t${it.kind.name}\t${it.title}\t${it.path ?: ""}\n" })
                } catch (_: Exception) {
                }
            }
            return kept.sortedByDescending { it.time }
        }
    }

    fun clear() {
        val d = dir ?: return
        synchronized(lock) {
            File(d, "actions.log").delete()
            try { File(d, "log_cleared").writeText(System.currentTimeMillis().toString()) } catch (_: Exception) { }
        }
    }

    /** Stored entries plus files that showed up on the phone, newest first. Blocking. */
    fun all(context: Context): List<LogEntry> {
        val d = dir ?: return emptyList()
        val stored = stored()
        val known = stored.mapNotNull { it.path }.toSet()
        val since = maxOf(System.currentTimeMillis() - KEEP_DAYS * DAY, clearedAt(d))
        val fresh = newFiles(context, since, 300).filter { it.path !in known }
        return (stored + fresh).sortedByDescending { it.time }
    }

    fun todayCount(context: Context): Int {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val d = dir ?: return 0
        val stored = stored().filter { it.time >= start }
        val known = stored.mapNotNull { it.path }.toSet()
        val fresh = newFiles(context, maxOf(start, clearedAt(d)), 500).count { it.path !in known }
        return stored.size + fresh
    }

    private fun newFiles(context: Context, sinceMillis: Long, limit: Int): List<LogEntry> {
        val args = Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${MediaStore.Files.FileColumns.DATA} NOT LIKE ? AND ${MediaStore.Files.FileColumns.DATA} NOT LIKE ? AND ${MediaStore.Files.FileColumns.DATA} NOT LIKE ? AND ${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL AND ${MediaStore.Files.FileColumns.SIZE}>0 AND ${MediaStore.Files.FileColumns.DATE_ADDED}>=?",
            )
            putStringArray(
                ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                arrayOf("%/Android/%", "%/.%", "%/${Trash.DIR_NAME}/%", (sinceMillis / 1000).toString()),
            )
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")
            putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
        }
        val out = ArrayList<LogEntry>()
        try {
            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                arrayOf(MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.DATE_ADDED),
                args,
                null,
            )?.use { cur ->
                val di = cur.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val ti = cur.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
                while (cur.moveToNext()) {
                    val path = cur.getString(di) ?: continue
                    if (!File(path).isFile) continue
                    out.add(LogEntry(cur.getLong(ti) * 1000, LogKind.NEW, "New file: ${File(path).name}", path))
                }
            }
        } catch (_: Exception) {
        }
        return out
    }
}
