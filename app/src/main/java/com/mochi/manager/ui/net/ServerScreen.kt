package com.mochi.manager.ui.net

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import com.mochi.manager.NetService
import com.mochi.manager.data.NetServers
import com.mochi.manager.data.ServerPrefs
import com.mochi.manager.ui.theme.LocalMochi
import java.io.File

/** Settings and Start/Stop for one network server (FTP, WebDAV, HTTP). */
@Composable
fun ServerScreen(kind: String, title: String, hasAccess: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember(kind) { ServerPrefs(context, kind, NetServers.defaultPort(kind)) }
    val server = NetServers.all.getValue(kind)
    val cfg = prefs.cfg
    val running = server.running
    val accent = LocalMochi.current.accent
    val showCopy = kind != "ftp"
    val showZip = kind == "http"
    var portText by remember(kind) { mutableStateOf(cfg.port.toString()) }
    var problem by remember { mutableStateOf<String?>(null) }

    val view = LocalView.current
    DisposableEffect(cfg.keepAwake, running) {
        view.keepScreenOn = cfg.keepAwake && running
        onDispose { view.keepScreenOn = false }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (running) {
                Text("$title is on", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                SelectionContainer {
                    Text(server.address, fontSize = 22.sp, color = accent, modifier = Modifier.padding(vertical = 6.dp))
                }
                if (cfg.passwordOn) {
                    Text(
                        "User: ${cfg.user}   Password: ${cfg.password}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                } else {
                    Text("Anyone on this Wi-Fi can connect", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                }
                Text(
                    when (kind) {
                        "http" -> "Open this address in a browser on the same Wi-Fi."
                        "webdav" -> "Add it as a network drive (Mac: Finder > Connect to Server) or in any WebDAV app."
                        else -> "Connect with FileZilla, Windows Explorer or any FTP app."
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(top = 6.dp),
                )
            } else {
                Text("$title is off", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            val shown = problem ?: if (!running) server.error else null
            if (shown != null) {
                Text(shown, fontSize = 13.sp, color = Color(0xFFE5566A), modifier = Modifier.padding(top = 8.dp))
            }
            Button(
                onClick = {
                    if (running) {
                        NetService.stop(context, kind)
                    } else {
                        val port = portText.toIntOrNull()
                        problem = when {
                            !hasAccess -> "Allow all files access first (from the Home page)."
                            port == null || port !in 1024..65535 -> "Port must be between 1024 and 65535."
                            !File(cfg.root).isDirectory -> "That shared folder doesn't exist."
                            cfg.passwordOn && (cfg.user.isBlank() || cfg.password.isBlank()) -> "Enter a username and password."
                            else -> null
                        }
                        if (problem == null) NetService.start(context, kind)
                    }
                },
                modifier = Modifier.padding(top = 12.dp),
            ) { Text(if (running) "Stop" else "Start") }
        }

        OutlinedTextField(
            value = portText,
            onValueChange = { t ->
                portText = t.filter { it.isDigit() }.take(5)
                portText.toIntOrNull()?.let { p -> prefs.update { it.copy(port = p) } }
            },
            label = { Text("Port") },
            singleLine = true,
            enabled = !running,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = cfg.root,
            onValueChange = { t -> prefs.update { it.copy(root = t) } },
            label = { Text("Shared folder") },
            singleLine = true,
            enabled = !running,
            modifier = Modifier.fillMaxWidth(),
        )

        CheckRow("Password login", cfg.passwordOn, !running) { on -> prefs.update { it.copy(passwordOn = on) } }
        if (cfg.passwordOn) {
            OutlinedTextField(
                value = cfg.user,
                onValueChange = { t -> prefs.update { it.copy(user = t.trim()) } },
                label = { Text("Username") },
                singleLine = true,
                enabled = !running,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = cfg.password,
                onValueChange = { t -> prefs.update { it.copy(password = t) } },
                label = { Text("Password") },
                singleLine = true,
                enabled = !running,
                visualTransformation = if (running) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
        ) {
            val all = cfg.canDelete && cfg.canUpload && cfg.canCreateFolder && cfg.canRename && cfg.canEdit &&
                (!showCopy || cfg.canCopy) && (!showZip || (cfg.canCompress && cfg.canExtract))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Access permissions", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Text("Select All", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                Checkbox(
                    checked = all,
                    enabled = !running,
                    onCheckedChange = { on ->
                        prefs.update {
                            it.copy(
                                canDelete = on, canUpload = on, canCreateFolder = on, canRename = on, canEdit = on,
                                canCopy = on, canCompress = on, canExtract = on,
                            )
                        }
                    },
                )
            }
            CheckRow("Delete", cfg.canDelete, !running) { on -> prefs.update { it.copy(canDelete = on) } }
            CheckRow("Upload files", cfg.canUpload, !running) { on -> prefs.update { it.copy(canUpload = on) } }
            CheckRow("Create folder", cfg.canCreateFolder, !running) { on -> prefs.update { it.copy(canCreateFolder = on) } }
            CheckRow("Rename", cfg.canRename, !running) { on -> prefs.update { it.copy(canRename = on) } }
            CheckRow("Edit file (replace existing files)", cfg.canEdit, !running) { on -> prefs.update { it.copy(canEdit = on) } }
            if (showCopy) CheckRow("Copy", cfg.canCopy, !running) { on -> prefs.update { it.copy(canCopy = on) } }
            if (showZip) {
                CheckRow("Compress", cfg.canCompress, !running) { on -> prefs.update { it.copy(canCompress = on) } }
                CheckRow("Extract", cfg.canExtract, !running) { on -> prefs.update { it.copy(canExtract = on) } }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Keep the screen lit for this page",
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = cfg.keepAwake, onCheckedChange = { on -> prefs.update { it.copy(keepAwake = on) } })
        }
        Text(
            "The server keeps running with the app closed. Use Stop here or in the notification. Change settings while it is off.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange, enabled = enabled)
        Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}
