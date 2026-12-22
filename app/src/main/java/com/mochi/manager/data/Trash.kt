package com.mochi.manager.data

import org.json.JSONObject
import java.io.File
import java.util.UUID

/** One deleted item waiting in the Recycle Bin. */
data class TrashEntry(
    val id: String,
    val name: String,
    val originalPath: String,
    val deletedAt: Long,
    val isDirectory: Boolean,
    /** The bin folder that holds this item and its meta.json. */
    val dir: File,
    val category: FileCategory,
) {
    val stored: File get() = File(dir, name)
}

/**
 * The Recycle Bin. Each storage volume keeps a hidden ".MochiTrash" folder at
 * its root, so moving an item in is a quick rename. Every deleted item lives in
 * its own sub-folder with a meta.json that remembers where it came from.
 * All functions block, so call them from a background dispatcher.
 */
object Trash {
    const val DIR_NAME = ".MochiTrash"
    const val RETENTION_DAYS = 30
    private const val META = "meta.json"
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun moveToTrash(paths: List<String>, roots: List<String>): FileOps.Result {
        val result = moveToTrashNow(paths, roots)
        if (result.done > 0) {
            ActionLog.add(
                LogKind.ACTION,
                "Moved ${if (result.done == 1 && paths.size == 1) File(paths[0]).name else "${result.done} items"} to the Recycle Bin",
                File(paths[0]).parent,
            )
        }
        return result
    }

    private fun moveToTrashNow(paths: List<String>, roots: List<String>): FileOps.Result {
        var done = 0
        var failed = 0
        for (path in paths) {
            try {
                val src = File(path)
                if (!src.exists()) {
                    failed++
                    continue
                }
                val dir = File(rootFor(path, roots), "$DIR_NAME/${UUID.randomUUID()}")
                if (!dir.mkdirs()) {
                    failed++
                    continue
                }
                val target = File(dir, src.name)
                val isDirectory = src.isDirectory
                val moved = src.renameTo(target) ||
                    (src.copyRecursively(target, overwrite = false) && src.deleteRecursively())
                if (!moved) {
                    dir.deleteRecursively()
                    failed++
                    continue
                }
                val meta = JSONObject()
                    .put("name", src.name)
                    .put("path", path)
                    .put("at", System.currentTimeMillis())
                    .put("dir", isDirectory)
                File(dir, META).writeText(meta.toString())
                done++
            } catch (e: Exception) {
                failed++
            }
        }
        return FileOps.Result(done = done, failed = failed)
    }

    /** Newest first, across all volumes. */
    fun list(roots: List<String>): List<TrashEntry> =
        roots.distinct()
            .flatMap { root ->
                File(root, DIR_NAME).listFiles()
                    ?.filter { it.isDirectory }
                    ?.mapNotNull { readEntry(it) }
                    ?: emptyList()
            }
            .sortedByDescending { it.deletedAt }

    /** Puts items back where they were. A name that is taken gets "(1)" added. */
    fun restore(entries: List<TrashEntry>): FileOps.Result {
        val result = restoreNow(entries)
        if (result.done > 0) {
            ActionLog.add(
                LogKind.ACTION,
                "Restored ${if (result.done == 1 && entries.size == 1) entries[0].name else "${result.done} items"} from the Recycle Bin",
                File(entries[0].originalPath).parent,
            )
        }
        return result
    }

    private fun restoreNow(entries: List<TrashEntry>): FileOps.Result {
        var done = 0
        var failed = 0
        for (entry in entries) {
            try {
                val original = File(entry.originalPath)
                val parent = original.parentFile
                if (parent == null || (!parent.exists() && !parent.mkdirs())) {
                    failed++
                    continue
                }
                val dest = if (original.exists()) {
                    FileOps.freeTarget(parent, original.name, entry.isDirectory)
                } else {
                    original
                }
                val stored = entry.stored
                val moved = stored.renameTo(dest) ||
                    (stored.copyRecursively(dest, overwrite = false) && stored.deleteRecursively())
                if (moved) {
                    entry.dir.deleteRecursively()
                    done++
                } else {
                    failed++
                }
            } catch (e: Exception) {
                failed++
            }
        }
        return FileOps.Result(done = done, failed = failed)
    }

    fun deleteForever(entries: List<TrashEntry>): FileOps.Result {
        val result = deleteForeverNow(entries)
        if (result.done > 0) ActionLog.add(LogKind.ACTION, "Deleted ${result.done} item${if (result.done == 1) "" else "s"} from the Recycle Bin for good")
        return result
    }

    private fun deleteForeverNow(entries: List<TrashEntry>): FileOps.Result {
        var done = 0
        var failed = 0
        for (entry in entries) {
            if (entry.dir.deleteRecursively()) done++ else failed++
        }
        return FileOps.Result(done = done, failed = failed)
    }

    fun clearAll(roots: List<String>): FileOps.Result {
        val entries = list(roots)
        val result = deleteForeverNow(entries)
        if (result.done > 0) ActionLog.add(LogKind.ACTION, "Emptied the Recycle Bin (${result.done} item${if (result.done == 1) "" else "s"})")
        roots.distinct().forEach { File(it, DIR_NAME).deleteRecursively() }
        return result
    }

    /** Removes items that have been in the bin longer than [RETENTION_DAYS]. */
    fun purgeExpired(roots: List<String>, now: Long = System.currentTimeMillis()) {
        val expired = list(roots).filter { now - it.deletedAt > RETENTION_DAYS * DAY_MS }
        deleteForeverNow(expired)
    }

    private fun rootFor(path: String, roots: List<String>): String =
        roots.filter { path == it || path.startsWith(it + File.separator) }
            .maxByOrNull { it.length }
            ?: roots.first()

    private fun readEntry(dir: File): TrashEntry? = try {
        val json = JSONObject(File(dir, META).readText())
        val name = json.getString("name")
        val stored = File(dir, name)
        if (stored.exists()) {
            TrashEntry(
                id = dir.name,
                name = name,
                originalPath = json.getString("path"),
                deletedAt = json.getLong("at"),
                isDirectory = json.getBoolean("dir"),
                dir = dir,
                category = FileLister.categoryOf(stored),
            )
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }
}
