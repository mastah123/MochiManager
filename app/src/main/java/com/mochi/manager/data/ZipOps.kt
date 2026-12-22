package com.mochi.manager.data

import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Make and open .zip files. Both return an error message, or null on success. */
object ZipOps {
    fun compress(paths: List<String>, target: File): String? {
        return try {
            ZipOutputStream(BufferedOutputStream(target.outputStream())).use { out ->
                for (path in paths) {
                    val root = File(path)
                    if (!root.exists() || root == target) continue
                    val base = root.parentFile ?: continue
                    root.walkTopDown().forEach { f ->
                        if (f == target) return@forEach
                        val name = f.relativeTo(base).path.replace(File.separatorChar, '/')
                        if (f.isDirectory) {
                            out.putNextEntry(ZipEntry("$name/"))
                            out.closeEntry()
                        } else if (f.canRead()) {
                            out.putNextEntry(ZipEntry(name).apply { time = f.lastModified() })
                            f.inputStream().use { it.copyTo(out) }
                            out.closeEntry()
                        }
                    }
                }
            }
            ActionLog.add(LogKind.ACTION, "Compressed ${if (paths.size == 1) File(paths[0]).name else "${paths.size} items"} into ${target.name}", target.path)
            null
        } catch (e: Exception) {
            target.delete()
            "Couldn't make the zip"
        }
    }

    fun extract(zip: File, destDir: File): String? {
        return try {
            destDir.mkdirs()
            val rootPath = destDir.canonicalPath + File.separator
            ZipFile(zip).use { zf ->
                for (entry in zf.entries()) {
                    val out = File(destDir, entry.name)
                    // Refuse names that climb out of the folder (zip-slip).
                    if (!out.canonicalPath.startsWith(rootPath)) continue
                    if (entry.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        zf.getInputStream(entry).use { input ->
                            out.outputStream().use { input.copyTo(it) }
                        }
                        if (entry.time > 0) out.setLastModified(entry.time)
                    }
                }
            }
            ActionLog.add(LogKind.ACTION, "Extracted ${zip.name}", destDir.path)
            null
        } catch (e: Exception) {
            "Couldn't open this zip"
        }
    }

    /** A folder name next to the zip that isn't taken yet. */
    fun freeFolder(zip: File): File {
        val base = zip.nameWithoutExtension
        var dir = File(zip.parentFile, base)
        var n = 2
        while (dir.exists()) dir = File(zip.parentFile, "$base ($n)").also { n++ }
        return dir
    }
}
