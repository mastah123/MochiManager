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
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

private val KINDS: List<Pair<String, Set<String>?>> = listOf(
    "All" to null,
    "Pictures" to IMAGE_EXT,
    "Videos" to setOf("mp4", "mkv", "avi", "mov", "3gp", "webm", "m4v"),
    "Audio" to setOf("mp3", "m4a", "wav", "flac", "ogg", "aac", "opus"),
    "Documents" to setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "epub"),
    "Archives" to setOf("zip", "rar", "7z", "tar", "gz"),
    "APKs" to setOf("apk", "xapk", "apks"),
)

/** Searches a folder for the biggest or oldest files, so you can free space. */
@Composable
fun BigFilesScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val settings = remember { AppSettings(ctx) }
    var picking by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf(Environment.getExternalStorageDirectory()) }
    var minMb by remember { mutableStateOf(100) }
    var kind by remember { mutableStateOf(0) }
    var age by remember { mutableStateOf(0) }
    var oldest by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    val results = remember { mutableStateListOf<File>() }
    val ticked = remember { mutableStateListOf<String>() }
    val dateFmt = remember { DateFormat.getDateInstance(DateFormat.SHORT) }

    fun search() {
        val root = folder
        val min = minMb * 1024L * 1024L
        val exts = KINDS[kind].second
        val cutoff = if (age == 0) Long.MAX_VALUE else System.currentTimeMillis() - age.toLong() * 86_400_000L
        val byOldest = oldest
        busy = true
        results.clear(); ticked.clear()
        status = "Searching ..."
        job = ImgTools.scope.launch {
            val found = ArrayList<File>()
            var n = 0
            for (f in root.walkTopDown().onEnter { !it.name.startsWith(".") }) {
                if (!isActive) break
                if (!f.isFile) continue
                n++
                if (n % 400 == 0) status = "Checked $n files, ${found.size} found ..."
                if (f.length() < min) continue
                if (f.lastModified() > cutoff) continue
                if (exts != null && f.extension.lowercase() !in exts) continue
                found.add(f)
            }
            val sorted = if (byOldest) found.sortedBy { it.lastModified() } else found.sortedByDescending { it.length() }
            results.addAll(sorted.take(200))
            status = if (found.isEmpty()) "Nothing matched in $n files."
            else "${found.size} file${if (found.size == 1) "" else "s"} found" + if (found.size > 200) " (showing 200)" else ""
            busy = false
        }
    }

    if (picking) PathPicker("Where to look", pickFolders = true, pickFiles = false, multi = false, onDismiss = { picking = false }) {
        folder = File(it.first()); results.clear(); ticked.clear(); status = ""; picking = false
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
                    results.removeAll { it.path in gone }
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
        PickRow("Where to look", folder.path, Icons.Filled.Folder, enabled = !busy) { picking = true }
        ToolCard("Filters") {
            Text("Bigger than", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            ChipRow(listOf(10, 100, 500, 1000), minMb, { if (it == 1000) "1 GB" else "$it MB" }, !busy) { minMb = it }
            Text("Type", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            ChipRow(KINDS.indices.toList(), kind, { KINDS[it].first }, !busy) { kind = it }
            Text("Not changed for", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            ChipRow(listOf(0, 30, 180, 365), age, { when (it) { 0 -> "Any time"; 30 -> "30 days"; 180 -> "6 months"; else -> "1 year" } }, !busy) { age = it }
            Text("Sort by", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            ChipRow(listOf(false, true), oldest, { if (it) "Oldest" else "Largest" }, !busy) { oldest = it }
            if (busy) OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { job?.cancel() }) { Text("Stop") }
            else Button(modifier = Modifier.fillMaxWidth(), onClick = { search() }) { Text("Search") }
            if (status.isNotEmpty()) Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        }
        if (results.isNotEmpty()) ToolCard("Results") {
            results.toList().forEach { f ->
                FileRow(f, f.path in ticked, ImgTools.fmt(f.length()) + "  ·  " + dateFmt.format(Date(f.lastModified())) + "\n" + (f.parent ?: ""), !busy) {
                    if (it) ticked.add(f.path) else ticked.remove(f.path)
                }
            }
        }
        if (ticked.isNotEmpty()) Button(
            modifier = Modifier.fillMaxWidth(), enabled = !busy, onClick = { confirm = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
        ) { Text("Remove ${ticked.size} ticked  (${ImgTools.fmt(ticked.sumOf { File(it).length() })})") }
    }
}
