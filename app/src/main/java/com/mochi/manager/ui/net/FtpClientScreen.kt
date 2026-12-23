package com.mochi.manager.ui.net

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.ActionLog
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.FtpClient
import com.mochi.manager.data.LogKind
import com.mochi.manager.data.RemoteItem
import com.mochi.manager.ui.theme.LocalMochi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/** The connection lives here so it survives swiping to another tab. */
private object FtpClientSession {
    val client = FtpClient()
    var loaded = false
    var host by mutableStateOf("")
    var port by mutableStateOf("21")
    var user by mutableStateOf("")
    var pass by mutableStateOf("")
    var anonymous by mutableStateOf(false)
    var connected by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var progress by mutableStateOf<String?>(null)
    var items by mutableStateOf<List<RemoteItem>>(emptyList())
    var cwd by mutableStateOf("/")
}

private fun uniqueFile(dir: File, name: String): File {
    var t = File(dir, name)
    val dot = name.lastIndexOf('.')
    val base = if (dot > 0) name.substring(0, dot) else name
    val ext = if (dot > 0) name.substring(dot) else ""
    var n = 2
    while (t.exists()) {
        t = File(dir, "$base ($n)$ext")
        n++
    }
    return t
}

/** Connect to another FTP server (a PC, NAS or router) and browse, download and upload. */
@Composable
fun FtpClientScreen(hasAccess: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = FtpClientSession
    val saved = remember { context.getSharedPreferences("ftpclient", Context.MODE_PRIVATE) }
    if (!st.loaded) {
        st.host = saved.getString("host", "") ?: ""
        st.port = saved.getString("port", "21") ?: "21"
        st.user = saved.getString("user", "") ?: ""
        st.anonymous = saved.getBoolean("anon", false)
        st.loaded = true
    }
    val accent = LocalMochi.current.accent
    var newFolder by remember { mutableStateOf(false) }
    var renameItem by remember { mutableStateOf<RemoteItem?>(null) }
    var deleteItem by remember { mutableStateOf<RemoteItem?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }

    fun runOp(block: () -> Unit) {
        if (st.busy) return
        st.busy = true
        st.message = null
        scope.launch(Dispatchers.IO) {
            try {
                block()
            } catch (e: Exception) {
                st.message = e.message ?: "Something went wrong"
                if (!st.client.connected) st.connected = false
            } finally {
                st.busy = false
                st.progress = null
            }
        }
    }

    fun refresh(path: String = st.client.cwd) {
        st.items = st.client.list(path)
        st.cwd = st.client.cwd
    }

    fun download(item: RemoteItem) {
        if (!hasAccess) {
            st.message = "Allow all files access first (from the Home page)."
            return
        }
        runOp {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            dir.mkdirs()
            val target = uniqueFile(dir, item.name)
            st.progress = "Downloading ${item.name}"
            try {
                st.client.download(item.name, target) { n -> st.progress = "Downloading ${item.name}  ${FileOps.formatSize(n)}" }
            } catch (e: Exception) {
                target.delete()
                throw e
            }
            ActionLog.add(LogKind.RECEIVED, "FTP download: ${target.name}", target.path)
            st.message = "Saved to Download/${target.name}"
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runOp {
                var name = "upload"
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) name = c.getString(0) ?: name
                }
                val stream = context.contentResolver.openInputStream(uri) ?: throw java.io.IOException("Can't read that file")
                st.progress = "Uploading $name"
                st.client.upload(name, stream) { n -> st.progress = "Uploading $name  ${FileOps.formatSize(n)}" }
                st.message = "Uploaded $name"
                refresh()
            }
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        if (!st.connected) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Connect to an FTP server", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                OutlinedTextField(
                    value = st.host, onValueChange = { st.host = it.trim() }, label = { Text("Host or IP") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = st.port, onValueChange = { st.port = it.filter { c -> c.isDigit() }.take(5) }, label = { Text("Port") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = st.anonymous, onCheckedChange = { st.anonymous = it })
                    Text("Anonymous", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                if (!st.anonymous) {
                    OutlinedTextField(
                        value = st.user, onValueChange = { st.user = it.trim() }, label = { Text("Username") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = st.pass, onValueChange = { st.pass = it }, label = { Text("Password") },
                        singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Button(
                    enabled = !st.busy,
                    onClick = {
                        val port = st.port.toIntOrNull()
                        if (st.host.isBlank() || port == null || port !in 1..65535) {
                            st.message = "Enter a host and a valid port."
                        } else {
                            saved.edit().putString("host", st.host).putString("port", st.port)
                                .putString("user", st.user).putBoolean("anon", st.anonymous).apply()
                            val user = if (st.anonymous) "anonymous" else st.user
                            val pass = if (st.anonymous) "mochi@" else st.pass
                            runOp {
                                st.progress = "Connecting"
                                st.client.connect(st.host, port, user, pass)
                                st.connected = true
                                refresh()
                            }
                        }
                    },
                ) { Text(if (st.busy) "Connecting" else "Connect") }
                st.message?.let { Text(it, fontSize = 13.sp, color = Color(0xFFE5566A)) }
                Text(
                    "Plain FTP only (no encryption). Use it on trusted Wi-Fi.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.outline,
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(enabled = !st.busy && st.cwd != "/", onClick = { runOp { refresh("..") } }) { Text("Up") }
                Text(
                    st.cwd, fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = accent,
                    maxLines = 1, modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { Thread { st.client.close() }.start(); st.connected = false; st.items = emptyList() }) {
                    Text("Disconnect")
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(enabled = !st.busy, onClick = { picker.launch(arrayOf("*/*")) }) { Text("Upload") }
                OutlinedButton(enabled = !st.busy, onClick = { newFolder = true }) { Text("New folder") }
                OutlinedButton(enabled = !st.busy, onClick = { runOp { refresh() } }) { Text("Refresh") }
            }
            val note = st.progress ?: st.message
            if (note != null) {
                Text(note, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(12.dp))
            }
            LazyColumn(Modifier.weight(1f)) {
                items(st.items, key = { it.name }) { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !st.busy) { if (item.isDir) runOp { refresh(item.name) } else download(item) }
                            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (item.isDir) Icons.Filled.Folder else Icons.Filled.InsertDriveFile, null,
                            tint = if (item.isDir) accent else MaterialTheme.colorScheme.outline,
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(item.name, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            Text(
                                if (item.isDir) item.date else "${FileOps.formatSize(item.size)}  ${item.date}",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.outline,
                            )
                        }
                        Box {
                            IconButton(onClick = { menuFor = item.name }) {
                                Icon(Icons.Filled.MoreVert, "More", tint = MaterialTheme.colorScheme.outline)
                            }
                            DropdownMenu(expanded = menuFor == item.name, onDismissRequest = { menuFor = null }) {
                                if (!item.isDir) {
                                    DropdownMenuItem(text = { Text("Download") }, onClick = { menuFor = null; download(item) })
                                }
                                DropdownMenuItem(text = { Text("Rename") }, onClick = { menuFor = null; renameItem = item })
                                DropdownMenuItem(text = { Text("Delete") }, onClick = { menuFor = null; deleteItem = item })
                            }
                        }
                    }
                }
            }
        }
    }

    if (newFolder) {
        TextPrompt("New folder", "", "Create", { newFolder = false }) { name ->
            newFolder = false
            runOp { st.client.mkdir(name); refresh() }
        }
    }
    renameItem?.let { item ->
        TextPrompt("Rename", item.name, "Rename", { renameItem = null }) { name ->
            renameItem = null
            runOp { st.client.rename(item.name, name); refresh() }
        }
    }
    deleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteItem = null },
            title = { Text("Delete ${item.name}?") },
            text = { Text("It is removed from the server for good. Folders must be empty.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteItem = null
                    runOp {
                        if (item.isDir) st.client.deleteDir(item.name) else st.client.deleteFile(item.name)
                        refresh()
                    }
                }) { Text("Delete", color = Color(0xFFE5566A)) }
            },
            dismissButton = { TextButton(onClick = { deleteItem = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TextPrompt(title: String, initial: String, action: String, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true,
                visualTransformation = VisualTransformation.None,
            )
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onOk(text.trim()) }) { Text(action) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
