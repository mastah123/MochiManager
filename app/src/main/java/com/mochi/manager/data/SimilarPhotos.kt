package com.mochi.manager.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.File

/** Finds pictures that look alike (resized, re-saved or lightly edited copies) with a tiny "difference hash". */
object SimilarPhotos {
    private val EXT = setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic")
    const val MAX = 6000

    fun list(dir: File): List<File> =
        dir.walkTopDown().onEnter { !it.name.startsWith(".") }
            .filter { it.isFile && it.extension.lowercase() in EXT }
            .take(MAX).toList()

    private fun lum(c: Int) = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000

    fun hash(f: File): Long? {
        return try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, o)
            if (o.outWidth <= 0 || o.outHeight <= 0) return null
            var s = 1
            while (o.outWidth / (s * 2) >= 64 && o.outHeight / (s * 2) >= 64) s *= 2
            val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s }) ?: return null
            val sm = Bitmap.createScaledBitmap(b, 9, 8, true)
            var h = 0L
            var bit = 0
            for (y in 0 until 8) for (x in 0 until 8) {
                if (lum(sm.getPixel(x, y)) > lum(sm.getPixel(x + 1, y))) h = h or (1L shl bit)
                bit++
            }
            if (sm !== b) sm.recycle()
            b.recycle()
            h
        } catch (_: Throwable) {
            null
        }
    }

    /** Groups of two or more pictures whose hashes differ in at most [maxDist] of 64 bits. */
    fun group(items: List<Pair<File, Long>>, maxDist: Int): List<List<File>> {
        val parent = IntArray(items.size) { it }
        fun find(x: Int): Int { var r = x; while (parent[r] != r) { parent[r] = parent[parent[r]]; r = parent[r] }; return r }
        for (i in items.indices) for (j in i + 1 until items.size) {
            if (java.lang.Long.bitCount(items[i].second xor items[j].second) <= maxDist) parent[find(i)] = find(j)
        }
        return items.indices.groupBy { find(it) }.values.filter { it.size > 1 }.map { g -> g.map { items[it].first } }
    }
}
