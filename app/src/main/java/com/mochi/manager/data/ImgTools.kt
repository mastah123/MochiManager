package com.mochi.manager.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.io.FileOutputStream

enum class ImgFormat(val label: String, val ext: String, val mime: String) {
    JPG("JPG", "jpg", "image/jpeg"), PNG("PNG", "png", "image/png"), WEBP("WebP", "webp", "image/webp")
}

/** Shared helpers for the image tools. Results go to Pictures/MochiManager (or Documents/MochiManager). */
object ImgTools {
    /** Work keeps running if you swipe to another tab. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val main = Handler(Looper.getMainLooper())

    fun toast(ctx: Context, text: String) {
        val app = ctx.applicationContext
        main.post { Toast.makeText(app, text, Toast.LENGTH_LONG).show() }
    }

    fun fmt(n: Long): String = when {
        n < 0 -> "?"
        n < 1024 -> "$n B"
        n < 1024 * 1024 -> "${n / 1024} KB"
        n < 1024L * 1024 * 1024 -> String.format("%.1f MB", n / 1048576.0)
        else -> String.format("%.2f GB", n / 1073741824.0)
    }

    fun nameOf(ctx: Context, uri: Uri): String {
        if (uri.scheme == "file") uri.path?.let { return File(it).name }
        try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst() && !it.isNull(0)) return it.getString(0)
            }
        } catch (_: Exception) {
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "file"
    }

    fun sizeOf(ctx: Context, uri: Uri): Long {
        if (uri.scheme == "file") uri.path?.let { return File(it).length() }
        try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
                if (it.moveToFirst() && !it.isNull(0)) return it.getLong(0)
            }
        } catch (_: Exception) {
        }
        return -1L
    }

    fun baseName(name: String) = name.substringBeforeLast('.', name).ifEmpty { "image" }

    fun rotationOf(ctx: Context, uri: Uri): Int = try {
        ctx.contentResolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
    } catch (_: Exception) {
        0
    }

    /**
     * Decodes an image with its EXIF turn applied. [scale] shrinks it (1 = original size);
     * [maxSide] (0 = no limit) caps the longer side. Only ever shrinks.
     */
    fun decode(ctx: Context, uri: Uri, scale: Float = 1f, maxSide: Int = 0): Bitmap {
        val cr = ctx.contentResolver
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0 || o.outHeight <= 0) error("Can't read this image")
        var f = scale.coerceIn(0.01f, 1f)
        if (maxSide > 0) f = minOf(f, maxSide.toFloat() / maxOf(o.outWidth, o.outHeight))
        val tw = maxOf(1, (o.outWidth * f).toInt())
        val th = maxOf(1, (o.outHeight * f).toInt())
        var s = 1
        while (o.outWidth / (s * 2) >= tw && o.outHeight / (s * 2) >= th) s *= 2
        val d = BitmapFactory.Options().apply { inSampleSize = s }
        var b = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, d) } ?: error("Can't decode this image")
        if (b.width != tw || b.height != th) {
            val scaled = Bitmap.createScaledBitmap(b, tw, th, true)
            if (scaled !== b) b.recycle()
            b = scaled
        }
        val rot = rotationOf(ctx, uri)
        if (rot != 0) {
            val r = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(rot.toFloat()) }, true)
            if (r !== b) b.recycle()
            b = r
        }
        return b
    }

    /** Turn (quarter turns, clockwise) and mirror a bitmap. */
    fun transform(b: Bitmap, quarterTurns: Int, flipH: Boolean, flipV: Boolean): Bitmap {
        if (quarterTurns % 4 == 0 && !flipH && !flipV) return b
        val m = Matrix()
        if (flipH) m.postScale(-1f, 1f)
        if (flipV) m.postScale(1f, -1f)
        m.postRotate((quarterTurns % 4) * 90f)
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
    }

    fun outDir(type: String = Environment.DIRECTORY_PICTURES, sub: String = "MochiManager"): File {
        @Suppress("DEPRECATION")
        val d = File(Environment.getExternalStoragePublicDirectory(type), sub)
        d.mkdirs()
        return d
    }

    fun uniqueFile(dir: File, base: String, ext: String): File {
        var f = File(dir, "$base.$ext")
        var i = 1
        while (f.exists()) { f = File(dir, "$base ($i).$ext"); i++ }
        return f
    }

    fun scan(ctx: Context, f: File, mime: String?) {
        try { MediaScannerConnection.scanFile(ctx.applicationContext, arrayOf(f.path), arrayOf(mime), null) } catch (_: Exception) { }
    }

    /** Writes the bitmap in the chosen format. JPG has no see-through areas, so they become white. */
    @Suppress("DEPRECATION")
    fun save(ctx: Context, bmp: Bitmap, format: ImgFormat, quality: Int, dir: File, base: String): File {
        var src = bmp
        var temp: Bitmap? = null
        if (format == ImgFormat.JPG && bmp.hasAlpha()) {
            temp = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
            Canvas(temp).apply { drawColor(Color.WHITE); drawBitmap(bmp, 0f, 0f, null) }
            src = temp
        }
        val file = uniqueFile(dir, base, format.ext)
        try {
            FileOutputStream(file).use { out ->
                val cf = when (format) {
                    ImgFormat.JPG -> Bitmap.CompressFormat.JPEG
                    ImgFormat.PNG -> Bitmap.CompressFormat.PNG
                    ImgFormat.WEBP -> if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
                }
                check(src.compress(cf, quality.coerceIn(1, 100), out)) { "Couldn't write ${file.name}" }
            }
        } catch (e: Throwable) {
            file.delete()
            throw e
        } finally {
            temp?.recycle()
        }
        scan(ctx, file, format.mime)
        return file
    }
}
