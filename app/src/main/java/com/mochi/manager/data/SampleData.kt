package com.mochi.manager.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Router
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
    /** Set for tiles that open something other than a file list. */
    val action: HomeAction? = null,
)

enum class HomeAction { RECYCLE_BIN, CLOUD, NOTES }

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
        // Second row, always visible.
        Category("Documents", Icons.Filled.Description, kind = MediaKind.DOCS),
        Category("Cleaner", Icons.Filled.CleaningServices),
        Category("Logger", Icons.Filled.History, "47", badgeRed = true),
        Category("Recycle Bin", Icons.Filled.Delete, action = HomeAction.RECYCLE_BIN),
        // Behind the arrow.
        Category("Note Editor", Icons.Filled.EditNote, action = HomeAction.NOTES),
        Category("Cloud Drive", Icons.Filled.Cloud, "NEW", badgeRed = true, action = HomeAction.CLOUD),
        Category("Network", Icons.Filled.Router),
        Category("Downloader", Icons.Filled.Download),
        Category("View on PC", Icons.Filled.Computer),
        Category("Encrypted", Icons.Filled.Lock),
        Category("Compressed", Icons.Filled.FolderZip),
        Category("Sender", Icons.Filled.Bolt),
    )

    val newFiles = listOf(
        NewFilesGroup("A moment ago", "4 images from Screenshots", 4, isImage = true, highlight = true),
        NewFilesGroup("1 min ago", "3 files from Download", 3, isImage = false),
        NewFilesGroup("Today", "12 images from Camera", 4, isImage = true),
    )
}
