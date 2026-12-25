package com.mochi.manager.ui.tools

import androidx.compose.foundation.layout.size
import android.os.Environment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File

/**
 * A small folder/file chooser that returns real paths (the system picker only gives content links).
 * Folder mode: browse, then "Use this folder". Otherwise tick files (and folders when [pickFolders]).
 */
@Composable
fun PathPicker(
    title: String,
    pickFolders: Boolean,
    pickFiles: Boolean,
    multi: Boolean,
    extensions: Set<String>? = null,
    onDismiss: () -> Unit,
    onPick: (List<String>) -> Unit,
) {
    val roots = remember {
        val internal = Environment.getExternalStorageDirectory()
        val others = File("/storage").listFiles()?.filter { it.isDirectory && it.name != "emulated" && it.name != "self" && it.canRead() }.orEmpty()
        listOf("Internal" to internal) + others.map { it.name to it }
    }
    var root by remember { mutableStateOf(roots.first().second) }
    var dir by remember { mutableStateOf(roots.first().second) }
    val ticked = remember { mutableStateListOf<String>() }
    val folderOnly = pickFolders && !pickFiles && !multi
    val entries = remember(dir) {
        (dir.listFiles()?.toList().orEmpty())
            .filter { it.isDirectory || (pickFiles && (extensions == null || it.extension.lowercase() in extensions)) }
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().systemBarsPadding(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (roots.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        roots.forEach { (n, f) -> OutlinedButton(onClick = { root = f; dir = f }) { Text(n) } }
                    }
                }
                Text(dir.path, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(Modifier.weight(1f)) {
                    if (dir.path != root.path) {
                        item {
                            Row(
                                Modifier.fillMaxWidth().clickable { dir.parentFile?.let { dir = it } }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.ArrowUpward, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Text("Up", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    items(entries, key = { it.path }) { f ->
                        val canTick = (f.isDirectory && pickFolders && multi) || (f.isFile && pickFiles)
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                if (f.isDirectory) dir = f
                                else if (multi) { if (f.path in ticked) ticked.remove(f.path) else ticked.add(f.path) }
                                else onPick(listOf(f.path))
                            }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (f.isFile && f.extension.lowercase() in IMAGE_EXT) {
                                UriThumb(android.net.Uri.fromFile(f), Modifier.size(44.dp))
                            } else Icon(
                                if (f.isDirectory) Icons.Filled.Folder else Icons.Filled.InsertDriveFile, null,
                                tint = if (f.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(f.name, Modifier.weight(1f), maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                            if (canTick && multi) {
                                Checkbox(checked = f.path in ticked, onCheckedChange = { if (it) ticked.add(f.path) else ticked.remove(f.path) })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancel") }
                    if (folderOnly) {
                        Button(onClick = { onPick(listOf(dir.path)) }) { Text("Use this folder") }
                    } else if (multi) {
                        if (pickFolders) OutlinedButton(onClick = { if (dir.path !in ticked) ticked.add(dir.path) }) { Text("Add this folder") }
                        Button(enabled = ticked.isNotEmpty(), onClick = { onPick(ticked.toList()) }) { Text("Select (${ticked.size})") }
                    }
                }
            }
        }
    }
}
