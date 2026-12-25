package com.mochi.manager.ui.tools

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.AppSettings
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.StorageRoots
import com.mochi.manager.data.Trash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Moves files to the Recycle Bin or deletes them, following the side-menu switch. Returns how many are gone. */
suspend fun removeFiles(ctx: Context, settings: AppSettings, paths: List<String>): Int = withContext(Dispatchers.IO) {
    val roots = (listOf(Environment.getExternalStorageDirectory().path) + StorageRoots.detect(ctx).map { it.path }).distinct()
    if (settings.recycleBin) Trash.moveToTrash(paths, roots) else FileOps.delete(paths)
    paths.count { !File(it).exists() }
}

/** One result line: tick box, preview, name and details. */
@Composable
fun FileRow(f: File, checked: Boolean, sub: String, enabled: Boolean = true, onCheck: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheck, enabled = enabled)
        if (f.extension.lowercase() in IMAGE_EXT) UriThumb(Uri.fromFile(f), Modifier.size(44.dp))
        else Icon(Icons.Filled.InsertDriveFile, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, fontSize = 11.sp, maxLines = 2, color = MaterialTheme.colorScheme.outline)
        }
    }
}
