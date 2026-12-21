package com.mochi.manager.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.media.ThumbnailUtils
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.mochi.manager.data.FileCategory
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Thumbs {
    private val cache = LruCache<String, Bitmap>(120)
    private val size = Size(192, 192)

    fun cached(key: String): Bitmap? = cache.get(key)

    fun load(path: String, video: Boolean): Bitmap? {
        val key = "$path|${File(path).lastModified()}"
        cache.get(key)?.let { return it }
        val bitmap = try {
            if (video) ThumbnailUtils.createVideoThumbnail(File(path), size, null)
            else ThumbnailUtils.createImageThumbnail(File(path), size, null)
        } catch (e: Exception) {
            null
        }
        if (bitmap != null) cache.put(key, bitmap)
        return bitmap
    }

    /** The icon of an APK file's app, drawn into a bitmap. */
    fun loadApkIcon(context: Context, path: String): Bitmap? {
        val key = keyOf(path)
        cache.get(key)?.let { return it }
        val bitmap = try {
            val pm = context.packageManager
            val info = pm.getPackageArchiveInfo(path, 0)
            val app = info?.applicationInfo ?: return null
            app.sourceDir = path
            app.publicSourceDir = path
            val drawable = app.loadIcon(pm)
            val out = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(out)
            drawable.setBounds(0, 0, 160, 160)
            drawable.draw(canvas)
            out
        } catch (e: Exception) {
            null
        }
        if (bitmap != null) cache.put(key, bitmap)
        return bitmap
    }

    fun keyOf(path: String) = "$path|${File(path).lastModified()}"
}

/** Picture or video preview in the file tile. Other files, and files still loading, show the pastel icon. */
@Composable
fun FileThumb(path: String, category: FileCategory, modifier: Modifier = Modifier) {
    if (!LocalThumbnails.current ||
        (category != FileCategory.IMAGE && category != FileCategory.VIDEO && category != FileCategory.APP)
    ) {
        FileIcon(category, modifier)
        return
    }
    val video = category == FileCategory.VIDEO
    val app = category == FileCategory.APP
    val context = androidx.compose.ui.platform.LocalContext.current
    val bitmap by produceState<Bitmap?>(Thumbs.cached(Thumbs.keyOf(path)), path) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                if (app) Thumbs.loadApkIcon(context, path) else Thumbs.load(path, video)
            }
        }
    }
    val shown = bitmap
    if (shown == null) {
        FileIcon(category, modifier)
        return
    }
    Box(modifier.size(width = 64.dp, height = 54.dp), contentAlignment = Alignment.Center) {
        Image(
            bitmap = shown.asImageBitmap(),
            contentDescription = null,
            contentScale = if (app) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        if (video) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
