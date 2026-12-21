package com.mochi.manager.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.mochi.manager.VideoPlayerActivity
import java.io.File

/** Opens a file in another app. Music and video open in our own players; other files go to other apps. */
object FileOpener {
    fun mimeOf(file: File): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"

    /** [chooser] true always asks which app (Open with); false uses the default app. */
    fun open(context: Context, path: String, chooser: Boolean) {
        val file = File(path)
        if (!file.isFile) {
            toast(context, "Folders can't be opened this way")
            return
        }
        if (!chooser && PlayerHub.isAudio(path)) {
            PlayerHub.play(context, path)
            return
        }
        if (!chooser && PlayerHub.isVideo(path)) {
            val intent = Intent(context, VideoPlayerActivity::class.java).putExtra("path", path)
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
