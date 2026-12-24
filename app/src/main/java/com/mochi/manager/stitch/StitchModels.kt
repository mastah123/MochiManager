package com.mochi.manager.stitch

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.Images.Media as M

enum class StitchTab { SCREENSHOTS, ALL }
enum class StitchMode { HORIZONTAL, VERTICAL }
enum class StitchSort(val label: String) {
    NEWEST("Added recently"), OLDEST("Added earliest"), NAME_ASC("Name A–Z"), NAME_DESC("Name Z–A")
}

/** ratio = width / height after EXIF orientation. */
data class StitchItem(val id: Long, val uri: Uri, val name: String, val dateAdded: Long, val ratio: Float)

/** Crop range as fractions (0..1) along the stitch axis of the image. */
data class StitchCrop(val start: Float = 0f, val end: Float = 1f)

object StitchMedia {
    /** The picker's item for a file on disk (same id the grid uses), or a stand-in if MediaStore doesn't know it. */
    @Suppress("DEPRECATION")
    fun forPath(ctx: Context, path: String): StitchItem {
        val f = java.io.File(path)
        ctx.contentResolver.query(M.EXTERNAL_CONTENT_URI, arrayOf(M._ID, M.WIDTH, M.HEIGHT, M.ORIENTATION), "${M.DATA} = ?", arrayOf(path), null)?.use { c ->
            if (c.moveToFirst()) {
                val w = c.getInt(1); val h = c.getInt(2); val rot = c.getInt(3)
                val ratio = if (w > 0 && h > 0) (if (rot == 90 || rot == 270) h.toFloat() / w else w.toFloat() / h).coerceIn(0.2f, 5f) else 1f
                val id = c.getLong(0)
                return StitchItem(id, ContentUris.withAppendedId(M.EXTERNAL_CONTENT_URI, id), f.name, f.lastModified() / 1000, ratio)
            }
        }
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(path, o)
        val ratio = if (o.outWidth > 0 && o.outHeight > 0) (o.outWidth.toFloat() / o.outHeight).coerceIn(0.2f, 5f) else 1f
        return StitchItem(-(path.hashCode().toLong().let { if (it == 0L) 1L else kotlin.math.abs(it) }), Uri.fromFile(f), f.name, f.lastModified() / 1000, ratio)
    }

    @Suppress("DEPRECATION")
    fun query(ctx: Context, screenshotsOnly: Boolean): List<StitchItem> {
        val projection = arrayOf(M._ID, M.DISPLAY_NAME, M.DATE_ADDED, M.WIDTH, M.HEIGHT, M.ORIENTATION)
        val selection = if (screenshotsOnly) "${M.DATA} LIKE ?" else null
        val args = if (screenshotsOnly) arrayOf("%/screenshot%/%") else null
        val out = ArrayList<StitchItem>()
        ctx.contentResolver.query(M.EXTERNAL_CONTENT_URI, projection, selection, args, "${M.DATE_ADDED} DESC")
            ?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val w = c.getInt(3)
                    val h = c.getInt(4)
                    val rot = c.getInt(5)
                    val ratio = if (w > 0 && h > 0) {
                        (if (rot == 90 || rot == 270) h.toFloat() / w else w.toFloat() / h).coerceIn(0.2f, 5f)
                    } else 1f
                    out += StitchItem(id, ContentUris.withAppendedId(M.EXTERNAL_CONTENT_URI, id), c.getString(1) ?: "", c.getLong(2), ratio)
                }
            }
        return out
    }
}

