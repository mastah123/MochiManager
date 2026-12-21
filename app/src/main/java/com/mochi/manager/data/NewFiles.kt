package com.mochi.manager.data

import android.content.ContentResolver
import android.content.Context
import android.os.Bundle
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** A burst of new files from one folder, shown as one card on the Home timeline. */
data class NewFilesGroup(
    val time: String,
    val title: String,
    val folder: String,
    val paths: List<String>,
    val highlight: Boolean = false,
)

/** Reads the newest files from the media database and groups them by folder and time. */
object NewFiles {
    private const val GAP_SECONDS = 30 * 60L
    private const val MAX_GROUPS = 10

    private class Entry(val path: String, val addedSec: Long)

    fun load(context: Context): List<NewFilesGroup> {
        val entries = query(context)
        val groups = mutableListOf<MutableList<Entry>>()
        for (e in entries) {
            val folder = File(e.path).parent ?: continue
            val last = groups.lastOrNull()
            val lastFirst = last?.firstOrNull()
            if (last != null && lastFirst != null && File(lastFirst.path).parent == folder &&
                lastFirst.addedSec - e.addedSec <= GAP_SECONDS
            ) {
                last.add(e)
            } else {
                if (groups.size >= MAX_GROUPS) break
                groups.add(mutableListOf(e))
            }
        }
        val now = System.currentTimeMillis()
        return groups.mapIndexed { index, g ->
            val folder = File(g[0].path).parent ?: ""
            val cats = g.map { FileLister.categoryOfName(File(it.path).name) }
            val noun = when {
                cats.all { it == FileCategory.IMAGE } -> if (g.size == 1) "image" else "images"
                cats.all { it == FileCategory.VIDEO } -> if (g.size == 1) "video" else "videos"
                cats.all { it == FileCategory.AUDIO } -> if (g.size == 1) "song" else "songs"
                else -> if (g.size == 1) "file" else "files"
            }
            NewFilesGroup(
                time = label(g[0].addedSec * 1000, now),
                title = "${g.size} $noun from ${File(folder).name.ifEmpty { folder }}",
                folder = folder,
                paths = g.take(4).map { it.path },
                highlight = index == 0 && now - g[0].addedSec * 1000 < 60 * 60 * 1000,
            )
        }
    }

    private fun query(context: Context): List<Entry> {
        val args = Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${MediaStore.Files.FileColumns.DATA} NOT LIKE ? AND ${MediaStore.Files.FileColumns.DATA} NOT LIKE ? AND ${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL AND ${MediaStore.Files.FileColumns.SIZE}>0",
            )
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf("%/Android/%", "%/.%"))
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")
            putInt(ContentResolver.QUERY_ARG_LIMIT, 150)
        }
        val out = mutableListOf<Entry>()
        try {
            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                arrayOf(MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.DATE_ADDED),
                args,
                null,
            )?.use { c ->
                val d = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val t = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
                while (c.moveToNext()) {
                    val path = c.getString(d) ?: continue
                    if (File(path).isFile) out.add(Entry(path, c.getLong(t)))
                }
            }
        } catch (_: Exception) {
        }
        return out
    }

    private fun label(millis: Long, now: Long): String {
        val minutes = (now - millis) / 60_000
        if (minutes < 1) return "A moment ago"
        if (minutes < 60) return "$minutes min ago"
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return when {
            millis >= startOfToday -> "Today"
            millis >= startOfToday - 24L * 3600 * 1000 -> "Yesterday"
            else -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))
        }
    }
}
