package com.mochi.manager.ui.browser

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/** Small icon on the folder front for well-known folder names. */
object FolderOverlays {
    fun forName(name: String): ImageVector? = when (name.lowercase()) {
        "dcim" -> Icons.Filled.PhotoCamera
        "download", "downloads" -> Icons.Filled.Download
        "android" -> Icons.Filled.Settings
        "movies" -> Icons.Filled.PlayArrow
        "music", "ringtones", "notifications", "alarms" -> Icons.Filled.MusicNote
        "pictures" -> Icons.Filled.Image
        else -> null
    }
}
