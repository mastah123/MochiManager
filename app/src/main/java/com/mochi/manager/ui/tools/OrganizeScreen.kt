package com.mochi.manager.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.AutoOrganize
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Pick a folder, choose how to sort, see what would move, then do it. Undo puts everything back. */
@Composable
fun OrganizeScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf<File?>(null) }
    var mode by remember { mutableStateOf(AutoOrganize.Mode.TYPE) }
    var plan by remember { mutableStateOf<List<AutoOrganize.Move>?>(null) }
    var done by remember { mutableStateOf<List<AutoOrganize.Move>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    if (picking) PathPicker("Folder to organize", pickFolders = true, pickFiles = false, multi = false, onDismiss = { picking = false }) {
        folder = File(it.first()); plan = null; done = emptyList(); status = ""; picking = false
    }

    ToolPage(modifier) {
        PickRow("Folder", folder?.path, Icons.Filled.Folder, enabled = !busy) { picking = true }
        ToolCard("Sort") {
            ChipRow(AutoOrganize.Mode.values().toList(), mode, { it.label }, !busy) { mode = it; plan = null }
            Hint("Only the files directly in the folder move. Files already in subfolders stay where they are.")
            Button(modifier = Modifier.fillMaxWidth(), enabled = folder != null && !busy, onClick = {
                val f = folder ?: return@Button
                val m = mode
                busy = true
                ImgTools.scope.launch {
                    val p = withContext(Dispatchers.IO) { AutoOrganize.plan(f, m) }
                    plan = p
                    status = if (p.isEmpty()) "Nothing to move here." else "${p.size} file${if (p.size == 1) "" else "s"} would move."
                    busy = false
                }
            }) { Text("Preview") }
            if (status.isNotEmpty()) Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        }
        val p = plan
        if (p != null && p.isNotEmpty()) {
            val root = folder
            ToolCard("What will happen") {
                p.groupBy { it.to.parentFile?.path ?: "" }.toSortedMap().forEach { (dir, list) ->
                    val rel = if (root != null) File(dir).relativeTo(root).path else dir
                    Text("$rel  ·  ${list.size} file${if (list.size == 1) "" else "s"}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Hint(list.take(3).joinToString(", ") { it.from.name } + if (list.size > 3) " ..." else "")
                }
            }
            Button(modifier = Modifier.fillMaxWidth(), enabled = !busy, onClick = {
                val moves = p
                busy = true
                ImgTools.scope.launch {
                    val r = withContext(Dispatchers.IO) { AutoOrganize.run(ctx, moves) }
                    done = r
                    plan = null
                    status = "Moved ${r.size} of ${moves.size} file${if (moves.size == 1) "" else "s"}."
                    busy = false
                    ImgTools.toast(ctx, status)
                }
            }) { Text("Organize ${p.size} files") }
        }
        if (done.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
                val d = done
                busy = true
                ImgTools.scope.launch {
                    val n = withContext(Dispatchers.IO) { AutoOrganize.undo(ctx, d) }
                    done = emptyList()
                    status = "Put $n file${if (n == 1) "" else "s"} back."
                    busy = false
                    ImgTools.toast(ctx, status)
                }
            }) { Text("Undo") }
        }
    }
}
