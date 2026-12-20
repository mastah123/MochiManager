package com.mochi.manager.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.ui.graphics.vector.ImageVector

// Still sample data: the Cleaner, Cloud Drive and Logger badges and the New Files timeline.
// They will be replaced by real data in later releases.

data class Category(
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
    val badgeRed: Boolean = false,
    /** Set for categories backed by real data; their badge is the real file count. */
    val kind: MediaKind? = null,
)

data class NewFilesGroup(
    val time: String,
    val title: String,
    val thumbs: Int,
    val isImage: Boolean,
    val highlight: Boolean = false,
)

object SampleData {
    val categories = listOf(
        Category("Music", Icons.Filled.MusicNote, kind = MediaKind.MUSIC),
        Category("Movies", Icons.Filled.Movie, kind = MediaKind.MOVIES),
        Category("APP", Icons.Filled.Android, kind = MediaKind.APPS),
        Category("Images", Icons.Filled.Image, kind = MediaKind.IMAGES),
        Category("Cleaner", Icons.Filled.CleaningServices),
        Category("Cloud Drive", Icons.Filled.Cloud, "NEW", badgeRed = true),
        Category("Logger", Icons.Filled.History, "47", badgeRed = true),
    )

    val newFiles = listOf(
        NewFilesGroup("A moment ago", "4 images from Screenshots", 4, isImage = true, highlight = true),
        NewFilesGroup("1 min ago", "3 files from Download", 3, isImage = false),
        NewFilesGroup("Today", "12 images from Camera", 4, isImage = true),
    )
}
