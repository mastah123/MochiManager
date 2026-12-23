package com.mochi.manager.ui.zip

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.FileOpener
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.ZipOps
import com.mochi.manager.ui.theme.LocalMochi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

private class ZipInfo(val name: String, val isDir: Boolean, val size: Long)

private class ZipRow(val name: String, val full: String, val isDir: Boolean, val size: Long)

private class ZipLoad(val loading: Boolean, val entries: List<ZipInfo>, val error: Boolean)

private const val OPEN_LIMIT = 200L * 1024 * 1024

private fun readZip(path: String): ZipLoad = try {
    ZipFile(File(path)).use { z ->
        ZipLoad(false, z.entries().asSequence().map { ZipInfo(it.name, it.isDirectory, it.size) }.toList(), false)
    }
} catch (_: Exception) {
    ZipLoad(false, emptyList(), true)
}

/** Copies one file out of the zip into the cache so it can be opened. */
private fun extractOne(zipPath: String, full: String, cache: File): File? {
    return try {
        ZipFile(File(zipPath)).use { z ->
            val entry = z.getEntry(full) ?: return null
            if (entry.size > OPEN_LIMIT) return null
            val dir = File(cache, "zipview")
            dir.mkdirs()
            val target = File(dir, "${System.nanoTime()}_${File(entry.name).name}")
            var total = 0L
            z.getInputStream(entry).use { i ->
                target.outputStream().use { o ->
                    val buf = ByteArray(65536)
                    while (true) {
                        val n = i.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > OPEN_LIMIT) {
                            target.delete()
                            return null
                        }
                        o.write(buf, 0, n)
                    }
                }
            }
            target
        }
    } catch (_: Exception) {
        null
    }
}

/** Shows what is inside a .zip. Tap a folder to go in, tap a file to open it. */
@Composable
fun ZipViewerScreen(zipPath: String, active: Boolean, onExtracted: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = LocalMochi.current.accent
    var inner by remember(zipPath) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val load by produceState(ZipLoad(true, emptyList(), false), zipPath) {
        value = withContext(Dispatchers.IO) { readZip(zipPath) }
    }
    BackHandler(enabled = active && inner.isNotEmpty()) {
        inner = inner.dropLast(1).substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }
    }
    val rows = remember(load, inner) {
        val dirs = LinkedHashMap<String, ZipRow>()
        val files = ArrayList<ZipRow>()
        for (e in load.entries) {
            if (!e.name.startsWith(inner) || e.name == inner) continue
            val rest = e.name.removePrefix(inner)
            if (rest.isEmpty() || rest.contains("..")) continue
            if (rest.contains('/')) {
                val seg = rest.substringBefore('/')
                if (seg.isNotEmpty()) dirs.getOrPut(seg) { ZipRow(seg, inner + seg + "/", true, 0L) }
            } else if (!e.isDir) {
                files.add(ZipRow(rest, e.name, false, e.size))
            }
        }
        dirs.values.sortedBy { it.name.lowercase() } + files.sortedBy { it.name.lowercase() }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "/" + inner,
                fontSize = 13.sp,
                color = accent,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Button(
                enabled = !busy && !load.error && !load.loading,
                onClick = {
                    busy = true
                    scope.launch {
                        val error = withContext(Dispatchers.IO) {
                            val zip = File(zipPath)
                            ZipOps.extract(zip, ZipOps.freeFolder(zip))
                        }
                        busy = false
                        Toast.makeText(context, error ?: "Extracted next to the zip", Toast.LENGTH_SHORT).show()
                        if (error == null) onExtracted()
                    }
                },
            ) { Text(if (busy) "Extracting" else "Extract all") }
        }
        when {
            load.loading -> Text("Reading...", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(16.dp))
            load.error -> Text("This zip can't be read.", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(16.dp))
            rows.isEmpty() -> Text("Empty folder", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(16.dp))
            else -> LazyColumn(Modifier.weight(1f)) {
                items(rows, key = { it.full }) { row ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (row.isDir) {
                                    inner = row.full
                                } else {
                                    scope.launch {
                                        val f = withContext(Dispatchers.IO) { extractOne(zipPath, row.full, context.cacheDir) }
                                        if (f != null) {
                                            FileOpener.open(context, f.path, chooser = false)
                                        } else {
                                            Toast.makeText(context, "Can't open this file (over 200 MB or unreadable)", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (row.isDir) Icons.Filled.Folder else Icons.Filled.InsertDriveFile,
                            null,
                            tint = if (row.isDir) accent else MaterialTheme.colorScheme.outline,
                        )
                        Text(
                            row.name,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        )
                        if (!row.isDir) {
                            Text(FileOps.formatSize(row.size), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }
}
