package com.mochi.manager.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Total size of a folder, worked out in the background and remembered for a minute. */
object FolderSizes {
    private class Entry(val modified: Long, val at: Long, val size: Long)

    private val cache = ConcurrentHashMap<String, Entry>()
    private val gate = Semaphore(2)

    suspend fun get(path: String, modified: Long): Long {
        val now = System.currentTimeMillis()
        val c = cache[path]
        if (c != null && c.modified == modified && now - c.at < 60_000) return c.size
        return gate.withPermit {
            withContext(Dispatchers.IO) {
                var total = 0L
                File(path).walkTopDown().forEach { if (it.isFile) total += it.length() }
                cache[path] = Entry(modified, System.currentTimeMillis(), total)
                total
            }
        }
    }

    fun clear() = cache.clear()
}
