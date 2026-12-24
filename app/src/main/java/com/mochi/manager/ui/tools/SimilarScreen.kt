package com.mochi.manager.ui.tools

import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.AppSettings
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.ImgTools
import com.mochi.manager.data.SimilarPhotos
import com.mochi.manager.data.StorageRoots
import com.mochi.manager.data.Trash
import kotlinx.coroutines.launch
import java.io.File

/** Finds pictures that look the same and lets you remove the extra copies. */
@Composable
fun SimilarScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val settings = remember { AppSettings(ctx) }
    var picking by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf<File?>(null) }
    var level by remember { mutableStateOf(8) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    val groups = remember { mutableStateListOf<List<File>>() }
    val ticked = remember { mutableStateListOf<String>() }

    fun scan() {
        val dir = folder ?: return
        val lv = level
        busy = true
        groups.clear(); ticked.clear()
        status = "Looking for pictures ..."
        ImgTools.scope.launch {
            val files = SimilarPhotos.list(dir)
            val hashed = ArrayList<Pair<File, Long>>()
            files.forEachIndexed { i, f ->
                if (i % 10 == 0) status = "Reading ${i + 1} of ${files.size} ..."
                SimilarPhotos.hash(f)?.let { hashed.add(f to it) }
            }
            val found = SimilarPhotos.group(hashed, lv)
            found.forEach { g ->
                val sorted = g.sortedByDescending { it.length() }
                groups.add(sorted)
                sorted.drop(1).forEach { ticked.add(it.path) }
            }
            status = if (found.isEmpty()) "No similar pictures found in ${files.size} pictures."
            else "${found.size} group${if (found.size == 1) "" else "s"} of similar pictures (from ${files.size} pictures)"
            busy = false
        }
    }

    if (picking) PathPicker("Choose the folder to check", pickFolders = true, pickFiles = false, multi = false, onDismiss = { picking = false }) {
        folder = File(it.first()); groups.clear(); ticked.clear(); status = ""; picking = false
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Remove ${ticked.size} picture${if (ticked.size == 1) "" else "s"}?") },
        text = { Text(if (settings.recycleBin) "They go to the Recycle Bin for 30 days." else "They are deleted for good.") },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                val list = ticked.toList()
                val toBin = settings.recycleBin
                busy = true
                ImgTools.scope.launch {
                    val roots = (listOf(Environment.getExternalStorageDirectory().path) + StorageRoots.detect(ctx).map { it.path }).distinct()
                    if (toBin) Trash.moveToTrash(list, roots) else FileOps.delete(list)
                    val gone = list.filter { !File(it).exists() }.toSet()
                    val keep = groups.map { g -> g.filter { it.path !in gone } }.filter { it.size > 1 }
                    groups.clear(); groups.addAll(keep)
                    ticked.removeAll { it in gone }
                    status = "Removed ${gone.size} picture${if (gone.size == 1) "" else "s"}"
                    busy = false
                    ImgTools.toast(ctx, status)
                }
            }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
    )

    ToolPage(modifier) {
        PickRow("Folder to check", folder?.path, Icons.Filled.Folder, enabled = !busy) { picking = true }
        ToolCard("How alike?") {
            ChipRow(listOf(4, 8, 12), level, { when (it) { 4 -> "Almost identical"; 8 -> "Similar"; else -> "Loose" } }, !busy) { level = it }
            Button(modifier = Modifier.fillMaxWidth(), enabled = folder != null && !busy, onClick = { scan() }) { Text(if (busy) "Working ..." else "Find similar pictures") }
            if (status.isNotEmpty()) Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        }
        groups.toList().forEachIndexed { gi, g ->
            ToolCard("Group ${gi + 1}  (${g.size} pictures)") {
                g.forEachIndexed { i, f ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = f.path in ticked, onCheckedChange = { if (it) ticked.add(f.path) else ticked.remove(f.path) }, enabled = !busy)
                        UriThumb(Uri.fromFile(f), Modifier.size(56.dp))
                        Spacer(Modifier.width(10.dp))
                        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                            Text(f.name, fontSize = 13.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                            Text(ImgTools.fmt(f.length()) + if (i == 0) "   biggest, kept by default" else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
        if (ticked.isNotEmpty()) Button(
            modifier = Modifier.fillMaxWidth(), enabled = !busy, onClick = { confirm = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
        ) { Text("Remove ${ticked.size} ticked") }
        Hint("Ticked pictures are the ones that will be removed. Check a group before removing: similar is not always the same. Up to ${SimilarPhotos.MAX} pictures are checked.")
    }
}
