package com.mochi.manager.data

import com.github.junrar.Junrar
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.PasswordRequiredException
import org.apache.commons.compress.archivers.ArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Make and open archives. Both return an error message, or null on success. */
object ZipOps {
    const val NEED_PASSWORD = "This archive needs a password"
    private val EXTS = listOf(".tar.gz", ".tgz", ".tar", ".gz", ".zip", ".7z", ".rar")

    /** Zip, 7z, rar, tar, tar.gz, tgz and gz can be extracted. */
    fun isArchive(name: String): Boolean = EXTS.any { name.endsWith(it, ignoreCase = true) }

    private fun stem(name: String): String {
        val ext = EXTS.firstOrNull { name.endsWith(it, ignoreCase = true) } ?: return name.substringBeforeLast('.', name)
        return name.dropLast(ext.length)
    }

    fun compress(paths: List<String>, target: File, password: String? = null): String? {
        if (!password.isNullOrEmpty()) return compressLocked(paths, target, password)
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

    /** A zip with AES-256 passwords on every file. */
    private fun compressLocked(paths: List<String>, target: File, password: String): String? {
        return try {
            val z = net.lingala.zip4j.ZipFile(target, password.toCharArray())
            val p = ZipParameters().apply {
                isEncryptFiles = true
                encryptionMethod = EncryptionMethod.AES
                aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                compressionLevel = CompressionLevel.NORMAL
            }
            for (path in paths) {
                val f = File(path)
                if (!f.exists() || f == target) continue
                if (f.isDirectory) z.addFolder(f, p) else z.addFile(f, p)
            }
            ActionLog.add(LogKind.ACTION, "Compressed ${if (paths.size == 1) File(paths[0]).name else "${paths.size} items"} into ${target.name} (password)", target.path)
            null
        } catch (e: Exception) {
            target.delete()
            "Couldn't make the zip"
        }
    }

    fun extract(zip: File, destDir: File, password: String? = null): String? {
        val existed = destDir.exists()
        val n = zip.name.lowercase()
        val err = try {
            when {
                n.endsWith(".7z") -> extract7z(zip, destDir, password)
                n.endsWith(".rar") -> extractRar(zip, destDir, password)
                n.endsWith(".tar.gz") || n.endsWith(".tgz") -> extractTar(zip, destDir, true)
                n.endsWith(".tar") -> extractTar(zip, destDir, false)
                n.endsWith(".gz") -> extractGz(zip, destDir)
                else -> extractZip(zip, destDir, password)
            }
        } catch (e: Exception) {
            "Couldn't open this archive"
        }
        if (err == null) ActionLog.add(LogKind.ACTION, "Extracted ${zip.name}", destDir.path)
        else if (!existed) destDir.deleteRecursively()
        return err
    }

    /** Refuses names that climb out of the folder (zip-slip). */
    private fun safe(dest: File, name: String): File? {
        val out = File(dest, name)
        return if (out.canonicalPath.startsWith(dest.canonicalPath + File.separator)) out else null
    }

    private fun extractZip(zip: File, destDir: File, pw: String?): String? {
        val z4 = try { net.lingala.zip4j.ZipFile(zip) } catch (_: Exception) { null }
        val locked = try { z4?.isEncrypted == true } catch (_: Exception) { false }
        if (z4 != null && locked) {
            if (pw.isNullOrEmpty()) return NEED_PASSWORD
            return try {
                destDir.mkdirs()
                z4.setPassword(pw.toCharArray())
                z4.extractAll(destDir.path)
                null
            } catch (e: net.lingala.zip4j.exception.ZipException) {
                "Wrong password, or the zip is damaged"
            }
        }
        destDir.mkdirs()
        ZipFile(zip).use { zf ->
            for (entry in zf.entries()) {
                val out = safe(destDir, entry.name) ?: continue
                if (entry.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    zf.getInputStream(entry).use { input -> out.outputStream().use { input.copyTo(it) } }
                    if (entry.time > 0) out.setLastModified(entry.time)
                }
            }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun extract7z(f: File, dest: File, pw: String?): String? {
        try {
            val sz = if (pw.isNullOrEmpty()) SevenZFile(f) else SevenZFile(f, pw.toCharArray())
            sz.use { z ->
                dest.mkdirs()
                val buf = ByteArray(64 * 1024)
                var e = z.nextEntry
                while (e != null) {
                    val out = safe(dest, e.name)
                    if (out != null) {
                        if (e.isDirectory) out.mkdirs()
                        else {
                            out.parentFile?.mkdirs()
                            out.outputStream().use { os ->
                                while (true) {
                                    val n = z.read(buf)
                                    if (n < 0) break
                                    os.write(buf, 0, n)
                                }
                            }
                        }
                    }
                    e = z.nextEntry
                }
            }
            return null
        } catch (e: PasswordRequiredException) {
            return NEED_PASSWORD
        } catch (e: Exception) {
            return if (!pw.isNullOrEmpty()) "Wrong password, or the archive is damaged" else "Couldn't open this 7z"
        }
    }

    private fun extractRar(f: File, dest: File, pw: String?): String? {
        return try {
            dest.mkdirs()
            if (pw.isNullOrEmpty()) Junrar.extract(f, dest) else Junrar.extract(f, dest, pw)
            null
        } catch (e: Exception) {
            val kind = e.javaClass.simpleName + " " + (e.message ?: "")
            when {
                kind.contains("V5", ignoreCase = true) -> "This is a RAR5 file, which can't be opened yet"
                kind.contains("password", ignoreCase = true) -> if (pw.isNullOrEmpty()) NEED_PASSWORD else "Wrong password"
                else -> "Couldn't open this rar"
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractTar(f: File, dest: File, gz: Boolean): String? {
        dest.mkdirs()
        val raw: InputStream = BufferedInputStream(FileInputStream(f))
        val src: InputStream = if (gz) GzipCompressorInputStream(raw) else raw
        TarArchiveInputStream(src).use { t ->
            val buf = ByteArray(64 * 1024)
            var e: ArchiveEntry? = t.nextEntry
            while (e != null) {
                val out = safe(dest, e.name)
                if (out != null) {
                    if (e.isDirectory) out.mkdirs()
                    else {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { os ->
                            while (true) {
                                val n = t.read(buf)
                                if (n < 0) break
                                os.write(buf, 0, n)
                            }
                        }
                    }
                }
                e = t.nextEntry
            }
        }
        return null
    }

    private fun extractGz(f: File, dest: File): String? {
        dest.mkdirs()
        val name = f.name.dropLast(3).ifEmpty { "file" }
        GzipCompressorInputStream(BufferedInputStream(FileInputStream(f))).use { input ->
            File(dest, name).outputStream().use { input.copyTo(it) }
        }
        return null
    }

    /** A folder name next to the archive that isn't taken yet. */
    fun freeFolder(zip: File): File {
        val base = stem(zip.name)
        var dir = File(zip.parentFile, base)
        var n = 2
        while (dir.exists()) dir = File(zip.parentFile, "$base ($n)").also { n++ }
        return dir
    }
}
