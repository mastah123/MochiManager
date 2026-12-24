package com.mochi.manager.data

import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** Logic for the file tools: checksums, batch rename, shredding and folder compare. */
object FileTools {
    fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    /** MD5, SHA-1 and SHA-256 in one read. Returns null if [active] turned false. */
    fun hash(f: File, active: () -> Boolean, progress: (Long) -> Unit): Map<String, String>? {
        val md = linkedMapOf("MD5" to MessageDigest.getInstance("MD5"), "SHA-1" to MessageDigest.getInstance("SHA-1"), "SHA-256" to MessageDigest.getInstance("SHA-256"))
        val buf = ByteArray(1 shl 20)
        var total = 0L
        f.inputStream().use { ins ->
            while (true) {
                if (!active()) return null
                val n = ins.read(buf)
                if (n < 0) break
                md.values.forEach { it.update(buf, 0, n) }
                total += n
                progress(total)
            }
        }
        return md.mapValues { hex(it.value.digest()) }
    }

    fun sha1(f: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        val buf = ByteArray(1 shl 20)
        f.inputStream().use { while (true) { val n = it.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        return hex(md.digest())
    }

    // ---- batch rename

    enum class Case(val label: String) { KEEP("Keep"), LOWER("lower"), UPPER("UPPER"), TITLE("Title Case") }

    class RenameRule(
        val find: String, val replace: String, val pattern: String,
        val start: Int, val digits: Int, val case: Case,
    )

    /** Splits "photo.jpg" into ("photo", ".jpg"); dot-files like ".nomedia" have no extension. */
    fun split(name: String): Pair<String, String> {
        val i = name.lastIndexOf('.')
        return if (i <= 0) name to "" else name.substring(0, i) to name.substring(i)
    }

    fun newName(f: File, index: Int, r: RenameRule): String {
        val (base, ext) = split(f.name)
        var b = if (r.find.isNotEmpty()) base.replace(r.find, r.replace) else base
        if (r.pattern.isNotEmpty()) {
            val date = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(f.lastModified()))
            b = r.pattern.replace("{name}", b).replace("{date}", date)
                .replace("{n}", (r.start + index).toString().padStart(r.digits, '0'))
        }
        b = when (r.case) {
            Case.KEEP -> b
            Case.LOWER -> b.lowercase()
            Case.UPPER -> b.uppercase()
            Case.TITLE -> b.split(' ').joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
        }
        return b + ext
    }

    fun validName(n: String) = n.isNotBlank() && !n.contains('/') && !n.contains('\u0000') && n != "." && n != ".."

    // ---- shredder

    private val rnd = SecureRandom()

    /** Overwrites the file (random passes, then zeros), renames it and deletes it. */
    fun shredFile(f: File, passes: Int, active: () -> Boolean, progress: (Long) -> Unit): Boolean {
        val len = f.length()
        try {
            if (len > 0) RandomAccessFile(f, "rws").use { raf ->
                val buf = ByteArray(1 shl 20)
                for (p in 1..passes) {
                    raf.seek(0)
                    var left = len
                    while (left > 0) {
                        if (!active()) return false
                        val n = minOf(buf.size.toLong(), left).toInt()
                        if (p < passes) rnd.nextBytes(buf) else java.util.Arrays.fill(buf, 0)
                        raf.write(buf, 0, n)
                        left -= n
                        progress(n.toLong())
                    }
                    raf.fd.sync()
                }
                raf.setLength(0)
            }
        } catch (_: Exception) {
            // Keep going: a file we can't overwrite is still removed below.
        }
        val parent = f.parentFile
        val scrambled = if (parent != null) File(parent, "." + java.lang.Long.toHexString(rnd.nextLong())) else f
        val target = if (scrambled != f && f.renameTo(scrambled)) scrambled else f
        return target.delete()
    }

    // ---- folder compare

    class Diff(val onlyA: List<String>, val onlyB: List<String>, val different: List<String>, val same: Int)

    private fun files(root: File): Map<String, File> =
        root.walkTopDown().filter { it.isFile }.associateBy { it.relativeTo(root).path }

    fun compare(a: File, b: File, deep: Boolean, active: () -> Boolean): Diff? {
        val fa = files(a)
        val fb = files(b)
        val onlyA = fa.keys.filter { it !in fb }.sorted()
        val onlyB = fb.keys.filter { it !in fa }.sorted()
        val diff = ArrayList<String>()
        var same = 0
        for ((rel, x) in fa) {
            val y = fb[rel] ?: continue
            if (!active()) return null
            val equal = if (x.length() != y.length()) false
            else if (deep) sha1(x) == sha1(y)
            else abs(x.lastModified() - y.lastModified()) < 2000
            if (equal) same++ else diff.add(rel)
        }
        return Diff(onlyA, onlyB, diff.sorted(), same)
    }

    /** Copies [rels] from one folder to the other, keeping the modified time. Returns how many worked. */
    fun copyAll(from: File, to: File, rels: List<String>, active: () -> Boolean): Int {
        var ok = 0
        for (rel in rels) {
            if (!active()) break
            try {
                val src = File(from, rel)
                val dst = File(to, rel)
                dst.parentFile?.mkdirs()
                src.copyTo(dst, overwrite = true)
                dst.setLastModified(src.lastModified())
                ok++
            } catch (_: Exception) {
            }
        }
        return ok
    }
}
