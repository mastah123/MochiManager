package com.mochi.manager.data

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties

/** Files moved into the Private Folder live in the app's own folder, where gallery and other apps can't see them. */
object PrivateStore {
    fun dir(ctx: Context): File {
        val d = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "private")
        d.mkdirs()
        try { File(d, ".nomedia").createNewFile() } catch (_: Exception) { }
        return d
    }

    private fun indexFile(ctx: Context) = File(dir(ctx), ".index")

    private fun load(ctx: Context): Properties {
        val p = Properties()
        try { FileInputStream(indexFile(ctx)).use { p.load(it) } } catch (_: Exception) { }
        return p
    }

    private fun save(ctx: Context, p: Properties) {
        try { FileOutputStream(indexFile(ctx)).use { p.store(it, null) } } catch (_: Exception) { }
    }

    fun list(ctx: Context): List<File> =
        dir(ctx).listFiles()?.filter { it.isFile && !it.name.startsWith(".") }?.sortedBy { it.name.lowercase() }.orEmpty()

    fun originalFolder(ctx: Context, stored: String): String? = load(ctx).getProperty(stored)

    private fun freeName(dir: File, name: String): File {
        var f = File(dir, name)
        var n = 1
        val stem = name.substringBeforeLast('.', name)
        val ext = if (name.contains('.')) "." + name.substringAfterLast('.') else ""
        while (f.exists()) { f = File(dir, "$stem ($n)$ext"); n++ }
        return f
    }

    private fun move(src: File, dest: File): Boolean {
        return try {
            if (!src.renameTo(dest)) {
                src.copyTo(dest, overwrite = false)
                if (!src.delete()) { dest.delete(); return false }
            }
            true
        } catch (_: Exception) {
            dest.delete()
            false
        }
    }

    /** Moves files in. Returns how many moved. */
    fun add(ctx: Context, paths: List<String>): Int {
        val d = dir(ctx)
        val idx = load(ctx)
        var ok = 0
        for (p in paths) {
            val src = File(p)
            if (!src.isFile) continue
            val dest = freeName(d, src.name)
            if (move(src, dest)) {
                idx.setProperty(dest.name, src.parent ?: "")
                ImgTools.scan(ctx, src, null)
                ok++
            }
        }
        save(ctx, idx)
        return ok
    }

    /** Moves files back to where they came from. Returns how many moved. */
    @Suppress("DEPRECATION")
    fun restore(ctx: Context, names: List<String>): Int {
        val d = dir(ctx)
        val idx = load(ctx)
        var ok = 0
        for (n in names) {
            val src = File(d, n)
            if (!src.isFile) continue
            var folder = File(idx.getProperty(n) ?: "")
            if (folder.path.isEmpty()) folder = File(Environment.getExternalStorageDirectory(), "Restored")
            folder.mkdirs()
            val dest = freeName(folder, n)
            if (move(src, dest)) {
                idx.remove(n)
                ImgTools.scan(ctx, dest, null)
                ok++
            }
        }
        save(ctx, idx)
        return ok
    }

    fun delete(ctx: Context, names: List<String>): Int {
        val d = dir(ctx)
        val idx = load(ctx)
        var ok = 0
        for (n in names) if (File(d, n).delete()) { idx.remove(n); ok++ }
        save(ctx, idx)
        return ok
    }
}
