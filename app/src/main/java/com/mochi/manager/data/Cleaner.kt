package com.mochi.manager.data

import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

enum class JunkKind(val title: String, val blurb: String, val checkedByDefault: Boolean) {
    TEMP("Temporary files", "Files ending in .tmp, .temp, .log, .cache and .dmp", true),
    THUMBS("Thumbnail cache", "Hidden .thumbnails folders and thumbdata files; the phone makes them again", true),
    EMPTY_FILES("Empty files", "Files with nothing inside", true),
    EMPTY_FOLDERS("Empty folders", "Folders with nothing inside", true),
    APKS("APK installers", "Install files you may have already used", false),
}

data class JunkGroup(val kind: JunkKind, val items: List<SizedFile>, val total: Long)

/** Looks for junk on the chosen storages and deletes what the user ticks. */
object Cleaner {
    private val tempExt = setOf("tmp", "temp", "log", "cache", "dmp")

    /** Blocking. [isActive] lets the caller stop the walk. */
    fun scan(roots: List<String>, isActive: () -> Boolean): List<JunkGroup> {
        val found = JunkKind.entries.associateWith { ArrayList<SizedFile>() }
        for (root in roots) {
            val start = File(root).toPath()
            if (!Files.isDirectory(start)) continue
            try {
                Files.walkFileTree(start, object : SimpleFileVisitor<Path>() {
                    override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                        if (!isActive()) return FileVisitResult.TERMINATE
                        val name = dir.fileName?.toString() ?: return FileVisitResult.CONTINUE
                        if (dir == start) return FileVisitResult.CONTINUE
                        if (dir.parent == start && name == "Android") return FileVisitResult.SKIP_SUBTREE
                        if (name == ".thumbnails") {
                            val f = dir.toFile()
                            found.getValue(JunkKind.THUMBS).add(SizedFile(f.path, name, sizeOf(f), f.lastModified(), true, "Thumbnail cache"))
                            return FileVisitResult.SKIP_SUBTREE
                        }
                        if (name.startsWith(".")) return FileVisitResult.SKIP_SUBTREE
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                        val name = file.fileName.toString()
                        val size = attrs.size()
                        val modified = attrs.lastModifiedTime().toMillis()
                        val ext = name.substringAfterLast('.', "").lowercase()
                        val kind = when {
                            name.startsWith(".thumbdata") -> JunkKind.THUMBS
                            name.startsWith(".") -> null
                            ext in tempExt -> JunkKind.TEMP
                            ext == "apk" -> JunkKind.APKS
                            size == 0L -> JunkKind.EMPTY_FILES
                            else -> null
                        }
                        if (kind != null) found.getValue(kind).add(SizedFile(file.toString(), name, size, modified))
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult = FileVisitResult.CONTINUE

                    override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
                        val name = dir.fileName?.toString() ?: return FileVisitResult.CONTINUE
                        if (dir != start && !name.startsWith(".") && dir.toFile().list()?.isEmpty() == true) {
                            found.getValue(JunkKind.EMPTY_FOLDERS).add(SizedFile(dir.toString(), name, 0L, 0L, true, "Empty folder"))
                        }
                        return FileVisitResult.CONTINUE
                    }
                })
            } catch (_: IOException) {
            }
            if (!isActive()) break
        }
        return JunkKind.entries.mapNotNull { kind ->
            val items = found.getValue(kind).sortedByDescending { it.size }
            if (items.isEmpty()) null else JunkGroup(kind, items, items.sumOf { it.size })
        }
    }

    /** Deletes [items]; returns how many went and how many bytes were freed. */
    fun delete(items: List<SizedFile>): Pair<Int, Long> {
        var count = 0
        var freed = 0L
        for (item in items) {
            val f = File(item.path)
            if (!f.exists()) continue
            val ok = if (f.isDirectory) {
                if (item.note == "Empty folder") f.delete() else f.deleteRecursively()
            } else {
                f.delete()
            }
            if (ok) {
                count++
                freed += item.size
            }
        }
        if (count > 0) ActionLog.add(LogKind.ACTION, "Cleaned $count junk item${if (count == 1) "" else "s"} (${FileOps.formatSize(freed)})")
        return count to freed
    }

    private fun sizeOf(dir: File): Long = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}
