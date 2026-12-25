package com.mochi.manager.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertDriveFile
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.FileOpener
import com.mochi.manager.data.ImgTools
import com.mochi.manager.data.Lock
import com.mochi.manager.data.LockBio
import com.mochi.manager.data.PrivateStore
import com.mochi.manager.ui.lock.PinPad
import com.mochi.manager.ui.lock.PinSetupDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Files hidden from the gallery and other apps. Needs the PIN to open. */
@Composable
fun PrivateScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var making by remember { mutableStateOf(false) }

    if (!Lock.pinSet) {
        ToolPage(modifier) {
            ToolCard("Private Folder") {
                Text("Files you move here are hidden from the gallery and other apps. Choose a PIN to protect it first.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                Button(modifier = Modifier.fillMaxWidth(), onClick = { making = true }) { Text("Create a PIN") }
            }
        }
        if (making) PinSetupDialog(verifyFirst = false, onDone = { making = false; Lock.privateOpen = true }, onDismiss = { making = false })
        return
    }
    if (!Lock.privateOpen) {
        val bio = remember { Lock.fingerprint && LockBio.available(ctx) }
        Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            PinPad(
                title = "Private Folder",
                subtitle = "Enter your PIN",
                onSubmit = { pin -> if (Lock.tryPin(pin)) { Lock.privateOpen = true; null } else Lock.errorText() },
                showFinger = bio,
                onFinger = { LockBio.prompt(ctx) { Lock.privateOpen = true } },
            )
        }
        return
    }

    var picking by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val ticked = remember { mutableStateListOf<String>() }
    val files = remember(tick) { PrivateStore.list(ctx) }

    if (picking) PathPicker("Choose files to hide", pickFolders = false, pickFiles = true, multi = true, onDismiss = { picking = false }) { list ->
        picking = false
        busy = true
        ImgTools.scope.launch {
            val n = withContext(Dispatchers.IO) { PrivateStore.add(ctx, list) }
            ImgTools.toast(ctx, "Hid $n of ${list.size} file${if (list.size == 1) "" else "s"}")
            tick++
            busy = false
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete ${ticked.size} file${if (ticked.size == 1) "" else "s"} for good?") },
        text = { Text("They skip the Recycle Bin and can't be brought back.") },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                val names = ticked.toList()
                ticked.clear()
                busy = true
                ImgTools.scope.launch {
                    val n = withContext(Dispatchers.IO) { PrivateStore.delete(ctx, names) }
                    ImgTools.toast(ctx, "Deleted $n")
                    tick++
                    busy = false
                }
            }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
    )

    ToolPage(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(modifier = Modifier.weight(1f), enabled = !busy, onClick = { picking = true }) { Text("Hide files") }
            OutlinedButton(modifier = Modifier.weight(1f), onClick = { Lock.privateOpen = false }) { Text("Lock now") }
        }
        ToolCard(if (files.isEmpty()) "Nothing hidden yet" else "${files.size} hidden file${if (files.size == 1) "" else "s"}") {
            files.forEach { f ->
                val from = PrivateStore.originalFolder(ctx, f.name)
                FileRow(f, f.name in ticked, ImgTools.fmt(f.length()) + (if (from != null) "\nfrom $from" else ""), !busy) {
                    if (it) ticked.add(f.name) else ticked.remove(f.name)
                }
            }
        }
        if (ticked.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(modifier = Modifier.weight(1f), enabled = !busy && ticked.size == 1, onClick = {
                    FileOpener.open(ctx, java.io.File(PrivateStore.dir(ctx), ticked.first()).path, chooser = false)
                }) { Text("Open") }
                Button(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
                    val names = ticked.toList()
                    ticked.clear()
                    busy = true
                    ImgTools.scope.launch {
                        val n = withContext(Dispatchers.IO) { PrivateStore.restore(ctx, names) }
                        ImgTools.toast(ctx, "Restored $n")
                        tick++
                        busy = false
                    }
                }) { Text("Restore") }
            }
            Button(
                modifier = Modifier.fillMaxWidth(), enabled = !busy, onClick = { confirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
            ) { Text("Delete ${ticked.size} for good") }
        }
        Hint("Hidden files are kept inside MochiManager's own folder, not encrypted. If you uninstall the app or clear its data they are deleted, so restore them first.")
    }
}
