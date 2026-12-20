package com.mochi.manager.data

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.coroutines.coroutineContext

/** Looks for files and folders by name on every storage, nearest folders first. */
object FileSearch {
    private const val MAX_RESULTS = 1000
    private const val BATCH = 25

    fun search(roots: List<String>, query: String): Flow<List<FileItem>> = flow {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return@flow
        val queue = ArrayList<File>()
        val seen = HashSet<String>()
        roots.forEach { root ->
            val dir = File(root)
            if (seen.add(runCatching { dir.canonicalPath }.getOrDefault(root))) queue.add(dir)
        }
        var head = 0
        var total = 0
        val batch = ArrayList<FileItem>()
        while (head < queue.size && total < MAX_RESULTS) {
            coroutineContext.ensureActive()
            val children = queue[head++].listFiles() ?: continue
            for (file in children) {
                if (file.name == Trash.DIR_NAME) continue
                val isDir = file.isDirectory
                if (isDir && !Files.isSymbolicLink(file.toPath())) queue.add(file)
                if (file.name.lowercase().contains(needle)) {
                    batch.add(FileItem(file.name, file.path, isDir, FileLister.categoryOf(file)))
                    total++
                    if (batch.size >= BATCH) {
                        emit(ArrayList(batch))
                        batch.clear()
                    }
                }
            }
        }
        if (batch.isNotEmpty()) emit(ArrayList(batch))
    }.flowOn(Dispatchers.IO)
}
