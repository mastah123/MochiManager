package com.mochi.manager.ui.tools

import android.os.Environment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.AppSettings
import com.mochi.manager.data.DupFinder
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/** Finds files with identical content, of any type, and removes the extra copies. */
@Composable
fun DupFilesScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val settings = remember { AppSettings(ctx) }
    var picking by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf(Environment.getExternalStorageDirectory()) }
    var minKb by remember { mutableStateOf(10) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    val groups = remember { mutableStateListOf<List<File>>() }
    val ticked = remember { mutableStateListOf<String>() }

    fun scan() {
        val root = folder
        val min = minKb * 1024L
        busy = true
        groups.clear(); ticked.clear()
        status = "Listing files ..."
        job = ImgTools.scope.launch {
            val found = DupFinder.find(root, min, { status = it }, { isActive })
            val shown = found.take(150)
            shown.forEach { g -> groups.add(g); g.drop(1).forEach { ticked.add(it.path) } }
            val wasted = found.sumOf { it[0].length() * (it.size - 1) }
            status = if (!isActive) "Stopped."
            else if (found.isEmpty()) "No identical files found."
            else "${found.size} group${if (found.size == 1) "" else "s"}, ${ImgTools.fmt(wasted)} used by extra copies" + if (found.size > 150) " (showing 150)" else ""
            busy = false
        }
    }

    if (picking) PathPicker("Folder to check", pickFolders = true, pickFiles = false, multi = false, onDismiss = { picking = false }) {
        folder = File(it.first()); groups.clear(); ticked.clear(); status = ""; picking = false
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Remove ${ticked.size} file${if (ticked.size == 1) "" else "s"}?") },
        text = { Text(if (settings.recycleBin) "They go to the Recycle Bin for 30 days." else "They are deleted for good.") },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                val list = ticked.toList()
                busy = true
                ImgTools.scope.launch {
                    removeFiles(ctx, settings, list)
                    val gone = list.filter { !File(it).exists() }.toSet()
                    val keep = groups.map { g -> g.filter { it.path !in gone } }.filter { it.size > 1 }
                    groups.clear(); groups.addAll(keep)
                    ticked.removeAll { it in gone }
                    status = "Removed ${gone.size} file${if (gone.size == 1) "" else "s"}"
                    busy = false
                    ImgTools.toast(ctx, status)
                }
            }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
    )

    ToolPage(modifier) {
        PickRow("Folder to check", folder.path, Icons.Filled.Folder, enabled = !busy) { picking = true }
        ToolCard("Ignore files smaller than") {
            ChipRow(listOf(10, 1024, 10240), minKb, { when (it) { 10 -> "10 KB"; 1024 -> "1 MB"; else -> "10 MB" } }, !busy) { minKb = it }
            if (busy) OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { job?.cancel() }) { Text("Stop") }
            else Button(modifier = Modifier.fillMaxWidth(), onClick = { scan() }) { Text("Find duplicates") }
            if (status.isNotEmpty()) Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        }
        groups.toList().forEachIndexed { gi, g ->
            ToolCard("Group ${gi + 1}  (${g.size} copies, ${ImgTools.fmt(g[0].length())} each)") {
                g.forEachIndexed { i, f ->
                    FileRow(f, f.path in ticked, (if (i == 0) "oldest, kept by default\n" else "") + (f.parent ?: ""), !busy) {
                        if (it) ticked.add(f.path) else ticked.remove(f.path)
                    }
                }
            }
        }
        if (ticked.isNotEmpty()) Button(
            modifier = Modifier.fillMaxWidth(), enabled = !busy, onClick = { confirm = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
        ) { Text("Remove ${ticked.size} ticked") }
        Hint("Files are matched by their whole content, so ticked copies really are the same. Leave at least one copy of each group unticked.")
    }
}
