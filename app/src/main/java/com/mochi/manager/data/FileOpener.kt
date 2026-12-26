package com.mochi.manager.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.mochi.manager.ImageViewerActivity
import com.mochi.manager.TextViewerActivity
import com.mochi.manager.VideoPlayerActivity
import com.mochi.manager.ViewerKinds
import java.io.File

/** Opens a file in another app. Music, video, images and text open in our own viewers; other files go to other apps. */
object FileOpener {
    /** Set by the app: opens a text file in the Note Editor. Returns false when it can't (file too big). */
    var textHandler: ((String) -> Boolean)? = null

    /** Set by the app: opens a .zip to show what is inside. */
    var zipHandler: ((String) -> Boolean)? = null
    const val NOTE_LIMIT = 1024 * 1024L

    fun mimeOf(file: File): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"

    /** Opens a file in one of our own viewers whatever its extension: "text", "image", "audio" or "video". */
    fun openAs(context: Context, path: String, kind: String) {
        if (!File(path).isFile) {
            toast(context, "Folders can't be opened this way")
            return
        }
        if (kind == "audio") {
            PlayerHub.play(context, path)
            return
        }
        val cls = when (kind) {
            "video" -> VideoPlayerActivity::class.java
            "image" -> ImageViewerActivity::class.java
            else -> TextViewerActivity::class.java
        }
        val intent = Intent(context, cls).putExtra("path", path)
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** [chooser] true always asks which app (Open with); false uses the default app. */
    fun open(context: Context, path: String, chooser: Boolean) {
        val file = File(path)
        if (!file.isFile) {
            toast(context, "Folders can't be opened this way")
            return
        }
        if (!chooser && PlayerHub.isAudio(path)) {
            // Android 13+ needs a yes before the music notification can show; playback starts either way.
            if (context is Activity && android.os.Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                context.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)
            }
            PlayerHub.play(context, path)
            return
        }
        if (!chooser && path.endsWith(".zip", true) && zipHandler?.invoke(path) == true) {
            return
        }
        if (!chooser && ViewerKinds.isText(path) && file.length() <= NOTE_LIMIT && textHandler?.invoke(path) == true) {
            return
        }
        val own = when {
            chooser -> null
            PlayerHub.isVideo(path) -> VideoPlayerActivity::class.java
            ViewerKinds.isImage(path) -> ImageViewerActivity::class.java
            ViewerKinds.isText(path) -> TextViewerActivity::class.java
            else -> null
        }
        if (own != null) {
            val intent = Intent(context, own).putExtra("path", path)
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val view = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mimeOf(file))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(if (chooser) Intent.createChooser(view, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) else view)
        } catch (e: Exception) {
            toast(context, "No app can open this file")
        }
    }

    private fun toast(context: Context, message: String) =
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
