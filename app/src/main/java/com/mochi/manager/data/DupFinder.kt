package com.mochi.manager.data

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/** Finds files with exactly the same content: same size first, then a quick sample, then the whole file. */
object DupFinder {
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    private fun sample(f: File): String = try {
        val md = MessageDigest.getInstance("MD5")
        FileInputStream(f).use { ins ->
            val buf = ByteArray(128 * 1024)
            val n = ins.read(buf)
            if (n > 0) md.update(buf, 0, n)
        }
        hex(md.digest())
    } catch (_: Exception) {
        "err:" + f.path
    }

    private fun full(f: File, alive: () -> Boolean): String = try {
        val md = MessageDigest.getInstance("MD5")
        FileInputStream(f).use { ins ->
            val buf = ByteArray(1 shl 20)
            while (true) {
                if (!alive()) return "stopped:" + f.path
                val n = ins.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        hex(md.digest())
    } catch (_: Exception) {
        "err:" + f.path
    }

    /** Groups of identical files, each group oldest first. Biggest waste first. */
    fun find(root: File, minSize: Long, onProgress: (String) -> Unit, alive: () -> Boolean): List<List<File>> {
        val bySize = HashMap<Long, MutableList<File>>()
        var n = 0
        for (f in root.walkTopDown().onEnter { !it.name.startsWith(".") }) {
            if (!alive()) return emptyList()
            if (!f.isFile) continue
            val len = f.length()
            if (len >= minSize) bySize.getOrPut(len) { mutableListOf() }.add(f)
            n++
            if (n % 500 == 0) onProgress("Listed $n files ...")
        }
        val cands = bySize.values.filter { it.size > 1 }
        val out = ArrayList<List<File>>()
        var done = 0
        for (g in cands) {
            if (!alive()) return emptyList()
            for (sg in g.groupBy { sample(it) }.values) {
                if (sg.size < 2) continue
                for (fg in sg.groupBy { full(it, alive) }.values) {
                    if (fg.size > 1) out.add(fg.sortedBy { it.lastModified() })
                }
            }
            done++
            if (done % 10 == 0) onProgress("Comparing $done of ${cands.size} ...")
        }
        return out.sortedByDescending { it[0].length() * (it.size - 1) }
    }
}
