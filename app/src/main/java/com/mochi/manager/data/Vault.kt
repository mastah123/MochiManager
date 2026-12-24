package com.mochi.manager.data

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Locks a file with a password. AES-256-GCM in 1 MB pieces (so big files don't need much memory),
 * key from the password with PBKDF2-SHA256. Nothing is stored or sent anywhere.
 */
object Vault {
    const val EXT = "mochi"
    private val MAGIC = "MOCHIVLT1".toByteArray()
    private const val CHUNK = 1 shl 20
    private const val ITER = 150_000

    class BadPassword : Exception("Wrong password or damaged file")

    private fun key(pw: CharArray, salt: ByteArray): SecretKeySpec {
        val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(f.generateSecret(PBEKeySpec(pw, salt, ITER, 256)).encoded, "AES")
    }

    private fun ivFor(base: ByteArray, i: Long): ByteArray {
        val v = base.copyOf()
        for (k in 0 until 8) v[11 - k] = (v[11 - k].toInt() xor ((i shr (8 * k)) and 255L).toInt()).toByte()
        return v
    }

    private fun readFull(inp: InputStream, buf: ByteArray): Int {
        var n = 0
        while (n < buf.size) {
            val r = inp.read(buf, n, buf.size - n)
            if (r < 0) break
            n += r
        }
        return n
    }

    fun encrypt(src: File, dest: File, pw: CharArray) {
        val rnd = SecureRandom()
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        val base = ByteArray(12).also { rnd.nextBytes(it) }
        val k = key(pw, salt)
        try {
            DataOutputStream(BufferedOutputStream(FileOutputStream(dest))).use { out ->
                out.write(MAGIC); out.write(salt); out.write(base)
                FileInputStream(src).use { inp ->
                    var cur = ByteArray(CHUNK)
                    var nxt = ByteArray(CHUNK)
                    var curN = readFull(inp, cur)
                    var i = 0L
                    while (true) {
                        val nxtN = if (curN < CHUNK) 0 else readFull(inp, nxt)
                        val last = nxtN <= 0
                        val c = Cipher.getInstance("AES/GCM/NoPadding")
                        c.init(Cipher.ENCRYPT_MODE, k, GCMParameterSpec(128, ivFor(base, i)))
                        c.updateAAD(byteArrayOf(if (last) 1 else 0))
                        val ct = c.doFinal(cur, 0, curN)
                        out.writeInt(if (last) ct.size or Int.MIN_VALUE else ct.size)
                        out.write(ct)
                        if (last) break
                        val t = cur; cur = nxt; nxt = t
                        curN = nxtN
                        i++
                    }
                }
            }
        } catch (e: Throwable) {
            dest.delete()
            throw e
        }
    }

    fun decrypt(src: File, dest: File, pw: CharArray) {
        try {
            DataInputStream(BufferedInputStream(FileInputStream(src))).use { inp ->
                val magic = ByteArray(MAGIC.size)
                inp.readFully(magic)
                if (!magic.contentEquals(MAGIC)) throw IllegalArgumentException("Not a MochiManager vault file")
                val salt = ByteArray(16).also { inp.readFully(it) }
                val base = ByteArray(12).also { inp.readFully(it) }
                val k = key(pw, salt)
                FileOutputStream(dest).use { out ->
                    var i = 0L
                    while (true) {
                        val h = inp.readInt()
                        val last = h < 0
                        val len = h and Int.MAX_VALUE
                        if (len < 16 || len > CHUNK + 64) throw IllegalArgumentException("Damaged file")
                        val ct = ByteArray(len)
                        inp.readFully(ct)
                        val c = Cipher.getInstance("AES/GCM/NoPadding")
                        c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, ivFor(base, i)))
                        c.updateAAD(byteArrayOf(if (last) 1 else 0))
                        out.write(c.doFinal(ct))
                        if (last) break
                        i++
                    }
                }
            }
        } catch (e: AEADBadTagException) {
            dest.delete()
            throw BadPassword()
        } catch (e: GeneralSecurityException) {
            dest.delete()
            throw BadPassword()
        } catch (e: Throwable) {
            dest.delete()
            throw e
        }
    }
}
