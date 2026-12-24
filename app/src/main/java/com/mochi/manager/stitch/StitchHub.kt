package com.mochi.manager.stitch

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** State of the Stitch page. It lives here so picking survives swiping to another tab. */
object StitchHub {
    var loaded by mutableStateOf(false)
    var images by mutableStateOf<List<StitchItem>>(emptyList())
    var tab by mutableStateOf(StitchTab.SCREENSHOTS)
    var sort by mutableStateOf(StitchSort.NEWEST)
    var mode by mutableStateOf<StitchMode?>(null)
    var croppingId by mutableStateOf<Long?>(null)
    var showSave by mutableStateOf(false)
    var plan by mutableStateOf<Stitcher.Plan?>(null)
    var saving by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    val selected = mutableStateListOf<StitchItem>()
    val crops = mutableStateMapOf<Long, StitchCrop>()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loadJob: Job? = null

    fun load(ctx: Context) {
        val app = ctx.applicationContext
        val screenshots = tab == StitchTab.SCREENSHOTS
        loadJob?.cancel()
        loadJob = scope.launch {
            images = try { withContext(Dispatchers.IO) { StitchMedia.query(app, screenshots) } } catch (_: Exception) { emptyList() }
            loaded = true
        }
    }

    fun sortedImages(): List<StitchItem> = when (sort) {
        StitchSort.NEWEST -> images.sortedByDescending { it.dateAdded }
        StitchSort.OLDEST -> images.sortedBy { it.dateAdded }
        StitchSort.NAME_ASC -> images.sortedBy { it.name.lowercase() }
        StitchSort.NAME_DESC -> images.sortedByDescending { it.name.lowercase() }
    }

    /** Selection order = list order, so numbers shift automatically on deselect. */
    fun toggle(item: StitchItem) {
        val i = selected.indexOfFirst { it.id == item.id }
        if (i >= 0) { selected.removeAt(i); crops.remove(item.id) } else selected.add(item)
    }

    fun openEditor(m: StitchMode) { mode = m; croppingId = null }
    fun closeEditor() { mode = null; croppingId = null; showSave = false }
    fun toggleCropping(id: Long) { croppingId = if (croppingId == id) null else id }
    fun setCrop(id: Long, c: StitchCrop) { crops[id] = c }
    fun clearAll() { selected.clear(); crops.clear(); closeEditor() }

    fun openSave(ctx: Context) {
        val app = ctx.applicationContext
        showSave = true; plan = null; croppingId = null
        val items = selected.toList(); val cr = crops.toMap(); val h = mode == StitchMode.HORIZONTAL
        scope.launch {
            try {
                plan = withContext(Dispatchers.Default) { Stitcher.plan(app, items, cr, h) }
            } catch (e: Throwable) {
                message = "Could not read images: ${e.message}"; showSave = false
            }
        }
    }

    fun closeSave() { if (!saving) showSave = false }

    fun save(ctx: Context, format: Exporter.Format, quality: Int) {
        val app = ctx.applicationContext
        val p = plan ?: return
        saving = true
        scope.launch {
            message = try {
                val where = withContext(Dispatchers.Default) {
                    val bmp = Stitcher.render(app, p)
                    try { Exporter.save(app, bmp, format, quality) } finally { bmp.recycle() }
                }
                "Saved to $where"
            } catch (e: Throwable) {
                "Save failed: ${e.message ?: e.javaClass.simpleName}"
            }
            saving = false; showSave = false
        }
    }
}

/** Small cached decoder for the thumbnails and the editor preview. */
object StitchImages {
    private val cache = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun load(ctx: Context, uri: Uri, minSide: Int): Bitmap? {
        val key = "$uri@$minSide"
        cache.get(key)?.let { return it }
        return try {
            val cr = ctx.contentResolver
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            if (o.outWidth <= 0 || o.outHeight <= 0) return null
            var s = 1
            while (minOf(o.outWidth, o.outHeight) / (s * 2) >= minSide) s *= 2
            val d = BitmapFactory.Options().apply { inSampleSize = s }
            var b = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, d) } ?: return null
            val rot = try {
                cr.openInputStream(uri)?.use {
                    when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270
                        else -> 0
                    }
                } ?: 0
            } catch (_: Exception) { 0 }
            if (rot != 0) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(rot.toFloat()) }, true)
            cache.put(key, b)
            b
        } catch (_: Throwable) {
            null
        }
    }
}
