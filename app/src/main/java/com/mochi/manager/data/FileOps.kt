package com.mochi.manager.data

import java.io.File
import java.text.DecimalFormat

/** File operations. Every function blocks, so call them from a background dispatcher. */
object FileOps {
    enum class Conflict { REPLACE, SKIP, KEEP_BOTH }

    data class Result(val done: Int = 0, val skipped: Int = 0, val failed: Int = 0)

    /** Names that already exist in [destDir] and would clash with a paste. */
    fun conflictNames(sources: List<String>, destDir: String, cut: Boolean): List<String> {
        val dest = File(destDir)
        return sources.map(::File)
            .filter { src -> File(dest, src.name).exists() && !(cut && sameFile(src.parentFile, dest)) }
            .map { it.name }
    }

    private fun label(paths: List<String>) =
        if (paths.size == 1) File(paths[0]).name else "${paths.size} items"

    fun paste(sources: List<String>, destDir: String, cut: Boolean, policy: Conflict): Result {
        val result = pasteNow(sources, destDir, cut, policy)
        if (result.done > 0) {
            val what = if (result.done == 1 && sources.size == 1) File(sources[0]).name else "${result.done} items"
            ActionLog.add(LogKind.ACTION, "${if (cut) "Moved" else "Copied"} $what to ${File(destDir).name.ifEmpty { destDir }}", destDir)
        }
        return result
    }

    private fun pasteNow(sources: List<String>, destDir: String, cut: Boolean, policy: Conflict): Result {
        val dest = File(destDir)
        var done = 0
        var skipped = 0
        var failed = 0
        for (path in sources) {
            val src = File(path)
            try {
                if (!src.exists()) {
                    failed++
                    continue
                }
                if (cut && sameFile(src.parentFile, dest)) {
                    skipped++
                    continue
                }
                if (src.isDirectory && isInside(src, dest)) {
                    failed++
                    continue
                }
                var target = File(dest, src.name)
                if (target.exists()) {
                    // Copying a file onto itself must never replace it.
                    if (sameFile(src, target) || policy == Conflict.KEEP_BOTH) {
                        target = uniqueTarget(dest, src)
                    } else if (policy == Conflict.SKIP) {
                        skipped++
                        continue
                    } else if (!target.deleteRecursively()) {
                        failed++
                        continue
                    }
                }
                val ok = if (cut) moveTo(src, target) else src.copyRecursively(target, overwrite = false)
                if (ok) done++ else failed++
            } catch (e: Exception) {
                failed++
            }
        }
        return Result(done, skipped, failed)
    }

    fun delete(paths: List<String>): Result {
        val result = deleteNow(paths)
        if (result.done > 0) {
            ActionLog.add(LogKind.ACTION, "Deleted ${if (result.done == 1 && paths.size == 1) File(paths[0]).name else "${result.done} items"}", File(paths[0]).parent)
        }
        return result
    }

    private fun deleteNow(paths: List<String>): Result {
        var done = 0
        var failed = 0
        for (path in paths) {
            val ok = try {
                File(path).deleteRecursively()
            } catch (e: Exception) {
                false
            }
            if (ok) done++ else failed++
        }
        return Result(done = done, failed = failed)
    }

    /** Returns an error message, or null when the rename worked. */
    fun rename(path: String, newName: String): String? {
        val error = validateName(newName)
        if (error != null) return error
        val src = File(path)
        val target = File(src.parentFile, newName)
        if (target.exists()) return "That name is already used here"
        return if (src.renameTo(target)) {
            ActionLog.add(LogKind.ACTION, "Renamed ${src.name} to $newName", target.path)
            null
        } else {
            "Couldn't rename"
        }
    }

    /** Creates a folder or an empty text file in [parent]. Returns an error message, or null on success. */
    fun create(parent: String, name: String, folder: Boolean): String? {
        val trimmed = name.trim()
        val error = validateName(trimmed)
        if (error != null) return error
        val fileName = if (!folder && !trimmed.contains('.')) "$trimmed.txt" else trimmed
        val target = File(parent, fileName)
        if (target.exists()) return "That name is already used here"
        val ok = try {
            if (folder) target.mkdir() else target.createNewFile()
        } catch (e: java.io.IOException) {
            false
        }
        if (ok) ActionLog.add(LogKind.ACTION, "Created ${if (folder) "folder" else "file"} $fileName", target.path)
        return if (ok) null else "Couldn't create it here"
    }

    fun validateName(name: String): String? = when {
        name.isBlank() -> "Enter a name"
        name.contains('/') -> "A name can't contain /"
        name == "." || name == ".." -> "Pick a different name"
        else -> null
    }

    /** Total size in bytes and number of files inside [paths], folders included. */
    fun measure(paths: List<String>): Pair<Long, Int> {
        var bytes = 0L
        var files = 0
        for (path in paths) {
            File(path).walkTopDown().filter { it.isFile }.forEach {
                bytes += it.length()
                files++
            }
        }
        return bytes to files
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unit = -1
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        return DecimalFormat("0.##").format(value) + " " + units[unit]
    }

    private fun moveTo(src: File, target: File): Boolean =
        src.renameTo(target) || (src.copyRecursively(target, overwrite = false) && src.deleteRecursively())

    private fun sameFile(a: File?, b: File?): Boolean =
        a != null && b != null && a.canonicalPath == b.canonicalPath

    private fun isInside(parent: File, child: File): Boolean {
        val p = parent.canonicalPath
        val c = child.canonicalPath
        return c == p || c.startsWith(p + File.separator)
    }

    private fun uniqueTarget(dest: File, src: File): File = freeTarget(dest, src.name, src.isDirectory)

    /** "name (1).ext" for files and "name (1)" for folders, first one that is free. */
    fun freeTarget(dest: File, name: String, isDirectory: Boolean): File {
        val file = File(name)
        val base = if (isDirectory) name else file.nameWithoutExtension
        val ext = if (isDirectory || file.extension.isEmpty()) "" else "." + file.extension
        var n = 1
        var candidate = File(dest, "$base ($n)$ext")
        while (candidate.exists()) {
            n++
            candidate = File(dest, "$base ($n)$ext")
        }
        return candidate
    }
}
