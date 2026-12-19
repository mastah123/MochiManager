package com.mochi.manager.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Locale

// Wireframe only: every value here is sample data and will be replaced
// by real device data in later releases.

data class StorageInfo(val title: String, val usedGb: Double, val totalGb: Double) {
    val fraction: Float get() = (usedGb / totalGb).toFloat().coerceIn(0f, 1f)
    val percent: Int get() = Math.round(fraction * 100)
    val summary: String get() = String.format(Locale.US, "%.2f GB / %.2f GB", usedGb, totalGb)
}

data class Category(
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
    val badgeRed: Boolean = false,
)

data class NewFilesGroup(
    val time: String,
    val title: String,
    val thumbs: Int,
    val isImage: Boolean,
    val highlight: Boolean = false,
)

data class FolderEntry(val name: String, val overlay: ImageVector? = null)

object SampleData {
    val storages = listOf(
        StorageInfo("Internal Storage", 28.84, 45.18),
        StorageInfo("SD card", 1.61, 7.40),
    )

    val categories = listOf(
        Category("Music", Icons.Filled.MusicNote, "5"),
        Category("Movies", Icons.Filled.Movie),
        Category("APP", Icons.Filled.Android, "3"),
        Category("Images", Icons.Filled.Image, "21"),
        Category("Cleaner", Icons.Filled.CleaningServices),
        Category("Cloud Drive", Icons.Filled.Cloud, "NEW", badgeRed = true),
        Category("Logger", Icons.Filled.History, "47", badgeRed = true),
    )

    val newFiles = listOf(
        NewFilesGroup("A moment ago", "4 images from Screenshots", 4, isImage = true, highlight = true),
        NewFilesGroup("1 min ago", "3 files from Download", 3, isImage = false),
        NewFilesGroup("Today", "12 images from Camera", 4, isImage = true),
    )

    val breadcrumb = listOf("storage", "emulated", "0")

    val folders = listOf(
        FolderEntry("DCIM", Icons.Filled.PhotoCamera),
        FolderEntry("Download", Icons.Filled.Download),
        FolderEntry("Amihan"),
        FolderEntry("Android", Icons.Filled.Settings),
        FolderEntry("backups"),
        FolderEntry("Lumenlab"),
        FolderEntry("Movies", Icons.Filled.PlayArrow),
        FolderEntry("Music", Icons.Filled.MusicNote),
        FolderEntry("Pictures", Icons.Filled.Image),
        FolderEntry("pocketforge"),
        FolderEntry("relay"),
        FolderEntry("Ringtones", Icons.Filled.MusicNote),
        FolderEntry("stackpad"),
        FolderEntry("Stitchgrid"),
        FolderEntry("Wordtap"),
        FolderEntry("Zipship"),
        FolderEntry("zipsync"),
    )
}
