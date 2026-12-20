package com.mochi.manager.data

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.coroutines.coroutineContext

/**
 * Looks for files and folders by name. [roots] are searched one after the other
 * in the order given (main storage first, then the SD card), and inside each one
 * the nearest folders come first. Hidden folders and Android/ are skipped, which
 * is where most of the slow, useless work is.
 */
object FileSearch {
    private const val MAX_RESULTS = 1000
    private const val BATCH = 20

    fun search(roots: List<String>, query: String): Flow<List<FileItem>> = flow {
        val needle = query.trim()
        if (needle.isEmpty()) return@flow
        val seen = HashSet<String>()
        var total = 0
        val batch = ArrayList<FileItem>()
        for (root in roots) {
            val start = File(root)
            if (!seen.add(runCatching { start.canonicalPath }.getOrDefault(root))) continue
            val queue = ArrayList<File>()
            queue.add(start)
            var head = 0
            while (head < queue.size && total < MAX_RESULTS) {
                coroutineContext.ensureActive()
                val dir = queue[head++]
                val names = dir.list() ?: continue
                for (name in names) {
                    if (name == Trash.DIR_NAME) continue
                    val matches = name.contains(needle, ignoreCase = true)
                    val hidden = name.startsWith(".")
                    // Only look inside a folder when it can be one we want to enter.
                    val file = File(dir, name)
                    val isDir = file.isDirectory
                    if (isDir && !hidden && !(dir === start && name == "Android") &&
                        !Files.isSymbolicLink(file.toPath())
                    ) {
                        queue.add(file)
                    }
                    if (matches) {
                        batch.add(FileItem(name, file.path, isDir, FileLister.categoryOf(file)))
                        total++
                        if (batch.size >= BATCH) {
                            emit(ArrayList(batch))
                            batch.clear()
                        }
                    }
                }
            }
            // Show what the first storage gave before moving on to the next.
            if (batch.isNotEmpty()) {
                emit(ArrayList(batch))
                batch.clear()
            }
        }
    }.flowOn(Dispatchers.IO)
}
