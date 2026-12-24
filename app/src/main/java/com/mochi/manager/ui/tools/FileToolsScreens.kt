package com.mochi.manager.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.ActionLog
import com.mochi.manager.data.FileTools
import com.mochi.manager.data.ImgTools
import com.mochi.manager.data.LogKind
import kotlinx.coroutines.launch
import java.io.File

private val dim @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

private fun copyText(ctx: Context, label: String, text: String) {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
}

// ---------------------------------------------------------------- Batch rename

@Composable
fun BatchRenameScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf<File?>(null) }
    val files = remember { mutableStateListOf<File>() }
    val off = remember { mutableStateListOf<String>() }
    var find by remember { mutableStateOf("") }
    var repl by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("1") }
    var digits by remember { mutableStateOf("3") }
    var case by remember { mutableStateOf(FileTools.Case.KEEP) }
    var undo by remember { mutableStateOf<List<Pair<File, File>>>(emptyList()) }
    var result by remember { mutableStateOf("") }

    fun load(f: File) {
        folder = f; files.clear(); off.clear(); result = ""
        files.addAll(f.listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase() }.orEmpty())
    }

    val rule = FileTools.RenameRule(find, repl, pattern, start.toIntOrNull() ?: 1, (digits.toIntOrNull() ?: 3).coerceIn(1, 9), case)
    val chosen = files.filter { it.path !in off }
    val preview = chosen.mapIndexed { i, f -> f to FileTools.newName(f, i, rule) }
    val names = preview.map { it.second }
    val others = files.filter { it.path in off }.map { it.name }.toSet()
    fun problem(f: File, n: String): String? = when {
        !FileTools.validName(n) -> "bad name"
        names.count { it == n } > 1 -> "duplicate"
        n != f.name && (n in others || File(f.parentFile, n).exists() && preview.none { it.first.name == n }) -> "already exists"
        else -> null
    }
    val problems = preview.count { problem(it.first, it.second) != null }
    val changes = preview.count { it.first.name != it.second }

    if (picking) PathPicker("Choose the folder", pickFolders = true, pickFiles = false, multi = false, onDismiss = { picking = false }) {
        picking = false; load(File(it.first()))
    }
    Column(modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { picking = true }) { Text("Choose folder") }
            Text(folder?.path ?: "No folder yet", fontSize = 12.sp, color = dim, modifier = Modifier.weight(1f))
        }
        if (folder != null) {
            Text("Rules (all optional)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(find, { find = it }, label = { Text("Find") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(repl, { repl = it }, label = { Text("Replace with") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(
                pattern, { pattern = it }, label = { Text("New name pattern") }, placeholder = { Text("Holiday {n}") },
                supportingText = { Text("{n} number, {name} current name, {date} modified date") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(start, { start = it.filter(Char::isDigit).take(6) }, label = { Text("Start at") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(digits, { digits = it.filter(Char::isDigit).take(1) }, label = { Text("Digits") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            ChipRow(FileTools.Case.values().toList(), case, { it.label }) { case = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Files (${chosen.size} of ${files.size} ticked)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { off.clear() }) { Text("All") }
                TextButton(onClick = { off.clear(); off.addAll(files.map { it.path }) }) { Text("None") }
            }
            files.toList().forEach { f ->
                val i = chosen.indexOf(f)
                val newN = if (i >= 0) preview[i].second else null
                val prob = if (newN != null) problem(f, newN) else null
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = f.path !in off, onCheckedChange = { if (it) off.remove(f.path) else off.add(f.path) })
                    Column(Modifier.weight(1f)) {
                        Text(f.name, fontSize = 13.sp, maxLines = 1, color = if (newN != null && newN != f.name) dim else MaterialTheme.colorScheme.onSurface)
                        if (newN != null && newN != f.name) {
                            Text("-> $newN" + if (prob != null) "   ($prob)" else "", fontSize = 13.sp, fontFamily = FontFamily.Monospace,
                                color = if (prob != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = changes > 0 && problems == 0, onClick = {
                    val done = ArrayList<Pair<File, File>>()
                    var failed = 0
                    // Two steps so names can swap or shift without clashing.
                    val temps = preview.filter { it.first.name != it.second }.map { (f, n) -> Triple(f, File(f.parentFile, ".mochi_${System.nanoTime()}_${f.name}"), n) }
                    val moved = ArrayList<Triple<File, File, String>>()
                    for (t in temps) if (t.first.renameTo(t.second)) moved.add(t) else failed++
                    for ((orig, temp, n) in moved) {
                        val dest = File(orig.parentFile, n)
                        if (temp.renameTo(dest)) done.add(dest to orig) else { temp.renameTo(orig); failed++ }
                    }
                    undo = done
                    ActionLog.add(LogKind.ACTION, "Batch renamed ${done.size} files", folder?.path)
                    folder?.let { load(it) }
                    result = "Renamed ${done.size} file${if (done.size == 1) "" else "s"}" + if (failed > 0) ", $failed failed" else ""
                    Toast.makeText(ctx, "Renamed ${done.size}", Toast.LENGTH_SHORT).show()
                }) { Text("Rename $changes") }
                OutlinedButton(enabled = undo.isNotEmpty(), onClick = {
                    var n = 0
                    undo.forEach { (now, orig) -> if (now.exists() && !orig.exists() && now.renameTo(orig)) n++ }
                    undo = emptyList()
                    folder?.let { load(it) }
                    result = "Undid $n rename${if (n == 1) "" else "s"}"
                }) { Text("Undo last") }
            }
            if (problems > 0) Text("$problems name problem${if (problems == 1) "" else "s"}: fix the rules or untick those files.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            if (result.isNotEmpty()) Text(result, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

// ---------------------------------------------------------------- Checksum

@Composable
fun ChecksumScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf(0) } // 0 none, 1 file A, 2 file B
    var a by remember { mutableStateOf<File?>(null) }
    var b by remember { mutableStateOf<File?>(null) }
    var hashA by remember { mutableStateOf<Map<String, String>?>(null) }
    var hashB by remember { mutableStateOf<Map<String, String>?>(null) }
    var busy by remember { mutableStateOf("") }
    var expected by remember { mutableStateOf("") }

    fun compute(f: File, which: Int) {
        busy = "Reading ${f.name} ..."
        ImgTools.scope.launch {
            val h = try { FileTools.hash(f, { true }) { done -> busy = "Reading ${f.name}: ${ImgTools.fmt(done)} of ${ImgTools.fmt(f.length())}" } } catch (_: Throwable) { null }
            if (which == 1) hashA = h else hashB = h
            busy = if (h == null) "Couldn't read ${f.name}" else ""
        }
    }
    if (picking != 0) PathPicker("Choose a file", pickFolders = false, pickFiles = true, multi = false, onDismiss = { picking = 0 }) {
        val f = File(it.first())
        if (picking == 1) { a = f; hashA = null; compute(f, 1) } else { b = f; hashB = null; compute(f, 2) }
        picking = 0
    }
    Column(modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picking = 1 }) { Text("Choose file") }
            OutlinedButton(onClick = { picking = 2 }, enabled = a != null) { Text("Compare with another file") }
        }
        if (busy.isNotEmpty()) Text(busy, fontSize = 13.sp)
        @Composable fun block(f: File?, h: Map<String, String>?) {
            if (f == null || h == null) return
            Text("${f.name}  (${ImgTools.fmt(f.length())})", style = MaterialTheme.typography.titleSmall)
            h.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(k, fontSize = 12.sp, color = dim)
                        Text(v, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                    TextButton(onClick = { copyText(ctx, k, v) }) { Text("Copy") }
                }
            }
        }
        block(a, hashA)
        block(b, hashB)
        val ha = hashA
        val hb = hashB
        if (ha != null && hb != null) {
            val same = ha["SHA-256"] == hb["SHA-256"]
            Text(if (same) "The two files are identical." else "The two files are different.", color = if (same) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
        if (ha != null) {
            OutlinedTextField(expected, { expected = it.trim().lowercase() }, label = { Text("Paste a checksum to check") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (expected.isNotEmpty()) {
                val hit = ha.entries.firstOrNull { it.value == expected }
                if (hit != null) Text("Match (${hit.key}).", color = MaterialTheme.colorScheme.primary)
                else if (expected.length in listOf(32, 40, 64)) Text("No match.", color = MaterialTheme.colorScheme.error)
                else Text("A checksum is 32 (MD5), 40 (SHA-1) or 64 (SHA-256) characters.", fontSize = 12.sp, color = dim)
            }
        }
    }
}

// ---------------------------------------------------------------- Shredder

@Composable
fun ShredderScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    val items = remember { mutableStateListOf<String>() }
    var passes by remember { mutableStateOf(3) }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val total = remember(items.toList()) { items.sumOf { p -> File(p).let { f -> if (f.isDirectory) f.walkTopDown().filter { it.isFile }.count() else 1 } } }

    if (picking) PathPicker("Choose files or folders to destroy", pickFolders = true, pickFiles = true, multi = true, onDismiss = { picking = false }) { list ->
        list.forEach { if (it !in items) items.add(it) }
        picking = false
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Destroy $total file${if (total == 1) "" else "s"}?") },
        text = { Text("They are overwritten and deleted for good. This skips the Recycle Bin and cannot be undone.") },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                val list = items.toList()
                val p = passes
                busy = true
                ImgTools.scope.launch {
                    var done = 0
                    var failed = 0
                    list.forEach { path ->
                        val root = File(path)
                        val targets = if (root.isDirectory) root.walkTopDown().filter { it.isFile }.toList() else listOf(root)
                        for (f in targets) {
                            status = "Destroying ${f.name} (${done + 1} of $total) ..."
                            if (FileTools.shredFile(f, p, { true }) { }) done++ else failed++
                        }
                        if (root.isDirectory) root.walkBottomUp().forEach { if (it.isDirectory) it.delete() }
                    }
                    ActionLog.add(LogKind.ACTION, "Shredded $done files")
                    status = "Destroyed $done file${if (done == 1) "" else "s"}" + if (failed > 0) ", $failed could not be removed" else ""
                    items.clear()
                    busy = false
                    ImgTools.toast(ctx, status)
                }
            }) { Text("Destroy", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
    )
    Column(modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Overwrites files with random data before deleting them.", fontSize = 13.sp, color = dim)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picking = true }, enabled = !busy) { Text("Choose") }
            OutlinedButton(onClick = { items.clear() }, enabled = items.isNotEmpty() && !busy) { Text("Clear list") }
        }
        items.toList().forEach { Text(it, fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
        if (items.isNotEmpty()) Text("$total file${if (total == 1) "" else "s"} selected", style = MaterialTheme.typography.titleSmall)
        Text("Overwrite passes", style = MaterialTheme.typography.titleSmall)
        ChipRow(listOf(1, 3, 7), passes, { "$it" }, !busy) { passes = it }
        Button(enabled = items.isNotEmpty() && !busy, onClick = { confirm = true }) { Text("Destroy files") }
        if (status.isNotEmpty()) Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        Text(
            "Honest limit: phones store data on flash memory, which can keep old copies in places an app can't reach. " +
                "This stops casual recovery tools, but it is not a guarantee against a lab. A factory reset with encryption is stronger.",
            fontSize = 12.sp, color = dim,
        )
    }
}

// ---------------------------------------------------------------- Folder compare / sync

@Composable
fun FolderSyncScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf(0) }
    var a by remember { mutableStateOf<File?>(null) }
    var b by remember { mutableStateOf<File?>(null) }
    var deep by remember { mutableStateOf(false) }
    var diff by remember { mutableStateOf<FileTools.Diff?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var removeExtra by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf(0) } // 1 = A to B, 2 = B to A

    fun run(from: File, to: File, d: FileTools.Diff, aToB: Boolean) {
        val add = if (aToB) d.onlyA else d.onlyB
        val extra = if (aToB) d.onlyB else d.onlyA
        val copy = add + d.different
        busy = true
        ImgTools.scope.launch {
            status = "Copying ${copy.size} files ..."
            val ok = FileTools.copyAll(from, to, copy) { true }
            var removed = 0
            if (removeExtra) extra.forEach { if (File(to, it).delete()) removed++ }
            ActionLog.add(LogKind.ACTION, "Synced ${from.name} to ${to.name}: $ok copied, $removed removed", to.path)
            status = "Done: $ok copied" + (if (removeExtra) ", $removed removed" else "") + (if (ok < copy.size) ", ${copy.size - ok} failed" else "")
            diff = FileTools.compare(a!!, b!!, deep) { true }
            busy = false
            ImgTools.toast(ctx, "Sync finished")
        }
    }

    if (picking != 0) PathPicker(if (picking == 1) "Choose folder A" else "Choose folder B", pickFolders = true, pickFiles = false, multi = false, onDismiss = { picking = 0 }) {
        if (picking == 1) a = File(it.first()) else b = File(it.first())
        diff = null; status = ""; picking = 0
    }
    val d = diff
    if (pending != 0 && d != null) {
        val aToB = pending == 1
        val copyN = (if (aToB) d.onlyA.size else d.onlyB.size) + d.different.size
        val delN = if (removeExtra) (if (aToB) d.onlyB.size else d.onlyA.size) else 0
        AlertDialog(
            onDismissRequest = { pending = 0 },
            title = { Text(if (aToB) "Copy A to B?" else "Copy B to A?") },
            text = { Text("$copyN file${if (copyN == 1) "" else "s"} will be copied or replaced" + if (delN > 0) " and $delN extra file${if (delN == 1) "" else "s"} deleted for good." else ".") },
            confirmButton = { TextButton(onClick = { pending = 0; run(if (aToB) a!! else b!!, if (aToB) b!! else a!!, d, aToB) }) { Text("Go") } },
            dismissButton = { TextButton(onClick = { pending = 0 }) { Text("Cancel") } },
        )
    }
    Column(modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { picking = 1 }, enabled = !busy) { Text("Folder A") }
            Text(a?.path ?: "not chosen", fontSize = 12.sp, color = dim, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { picking = 2 }, enabled = !busy) { Text("Folder B") }
            Text(b?.path ?: "not chosen", fontSize = 12.sp, color = dim, modifier = Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = deep, onCheckedChange = { deep = it })
            Text("Compare contents (slower, ignores dates)", fontSize = 13.sp)
        }
        Button(enabled = a != null && b != null && !busy, onClick = {
            busy = true; status = "Comparing ..."
            val fa = a!!; val fb = b!!; val dp = deep
            ImgTools.scope.launch {
                diff = try { FileTools.compare(fa, fb, dp) { true } } catch (_: Throwable) { null }
                status = if (diff == null) "Couldn't compare" else ""
                busy = false
            }
        }) { Text("Compare") }
        if (status.isNotEmpty()) Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        if (d != null) {
            Text("Same: ${d.same}   Different: ${d.different.size}   Only in A: ${d.onlyA.size}   Only in B: ${d.onlyB.size}", style = MaterialTheme.typography.titleSmall)
            @Composable fun list(title: String, rels: List<String>) {
                if (rels.isEmpty()) return
                Text("$title (${rels.size})", fontSize = 13.sp, color = dim)
                rels.take(60).forEach { Text(it, fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
                if (rels.size > 60) Text("... and ${rels.size - 60} more", fontSize = 12.sp, color = dim)
            }
            list("Only in A", d.onlyA)
            list("Only in B", d.onlyB)
            list("Different", d.different)
            if (d.onlyA.isEmpty() && d.onlyB.isEmpty() && d.different.isEmpty()) Text("The folders match.", color = MaterialTheme.colorScheme.primary)
            else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = removeExtra, onCheckedChange = { removeExtra = it })
                    Text("Also delete files that only exist in the destination", fontSize = 13.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !busy, onClick = { pending = 1 }) { Text("Copy A to B") }
                    Button(enabled = !busy, onClick = { pending = 2 }) { Text("Copy B to A") }
                }
                Text("Different files are replaced by the copy from the source side. Empty folders are ignored.", fontSize = 12.sp, color = dim)
            }
        }
    }
}
