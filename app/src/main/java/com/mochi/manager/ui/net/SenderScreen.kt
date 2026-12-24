package com.mochi.manager.ui.net

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.PcServer
import com.mochi.manager.data.Sender

@Composable
fun SenderScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val mode = Sender.mode
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { Sender.addUri(ctx, it) }
    }
    DisposableEffect(mode) {
        if (mode == 0) Sender.startBrowse(ctx)
        onDispose { Sender.stopBrowse() }
    }
    com.mochi.manager.ui.tools.ToolPage(modifier) {
        com.mochi.manager.ui.tools.ChipRow(listOf(0, 1, 2), mode, { listOf("Send", "Receive", "Share link")[it] }) { Sender.mode = it }
        if (mode != 1) com.mochi.manager.ui.tools.ToolCard("Files (${Sender.items.size})") {
            if (Sender.items.isEmpty()) com.mochi.manager.ui.tools.Hint("None yet. Add files here, or select files in a folder and choose More > Send.")
            Sender.items.toList().take(30).forEach { Text("${it.name}   ${Sender.fmt(it.size)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface) }
            if (Sender.items.size > 30) Text("... and ${Sender.items.size - 30} more", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(modifier = Modifier.weight(1f), onClick = { picker.launch(arrayOf("*/*")) }) { Text("Add files") }
                OutlinedButton(modifier = Modifier.weight(1f), onClick = { Sender.items.clear() }, enabled = Sender.items.isNotEmpty() && !Sender.sending && !Sender.sharing) { Text("Clear") }
            }
        }
        when (mode) {
            0 -> SendPart()
            1 -> ReceivePart()
            else -> SharePart()
        }
        if (Sender.status.isNotEmpty()) com.mochi.manager.ui.tools.ToolCard { Text(Sender.status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun SendPart() {
    var ip by remember { mutableStateOf("") }
    com.mochi.manager.ui.tools.ToolCard("Nearby phones") {
    com.mochi.manager.ui.tools.Hint("The other phone needs MochiManager open on its Receive tab, on the same Wi-Fi.")
    if (Sender.nearby.isEmpty()) com.mochi.manager.ui.tools.Hint("Looking ...")
    Sender.nearby.toList().forEach { p ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.name, color = MaterialTheme.colorScheme.onSurface)
                Text(p.ip, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            }
            Button(enabled = Sender.items.isNotEmpty() && !Sender.sending, onClick = { Sender.send(p.ip, p.port) }) { Text("Send") }
        }
    }
    }
    com.mochi.manager.ui.tools.ToolCard("Or type its address") {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(ip, { ip = it.trim() }, label = { Text("IP address") }, placeholder = { Text("192.168.1.20") }, singleLine = true, modifier = Modifier.weight(1f))
        Button(enabled = ip.isNotEmpty() && Sender.items.isNotEmpty() && !Sender.sending, onClick = { Sender.send(ip, Sender.PORT) }) { Text("Send") }
    }
    if (Sender.sending) OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { Sender.cancelSend() }) { Text("Cancel sending") }
    }
}

@Composable
private fun ReceivePart() {
    val ctx = LocalContext.current
    com.mochi.manager.ui.tools.ToolCard("Receive files") {
    Text("Turn this on and the other phone can send you files. You always get an Accept or Decline first.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
    if (Sender.receiving) {
        Text("This phone is visible as \"MochiManager ${android.os.Build.MODEL}\"", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
        Text("Address: ${PcServer.localIp() ?: "no Wi-Fi"}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { Sender.stopReceive() }) { Text("Stop receiving") }
    } else {
        Button(modifier = Modifier.fillMaxWidth(), onClick = { Sender.startReceive(ctx) }) { Text("Start receiving") }
    }
    com.mochi.manager.ui.tools.Hint("Saved in Download/MochiReceived. Keep MochiManager open while files arrive.")
    }
}

@Composable
private fun SharePart() {
    val ctx = LocalContext.current
    com.mochi.manager.ui.tools.ToolCard("Share a link") {
    Text("Anyone on your Wi-Fi who opens the link can download these files. No app needed on their side.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
    if (Sender.sharing) {
        androidx.compose.foundation.text.selection.SelectionContainer { Text(Sender.shareUrl, fontSize = 16.sp, color = com.mochi.manager.ui.theme.LocalMochi.current.accent) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(modifier = Modifier.weight(1f), onClick = {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("link", Sender.shareUrl))
                Toast.makeText(ctx, "Link copied", Toast.LENGTH_SHORT).show()
            }) { Text("Copy link") }
            OutlinedButton(modifier = Modifier.weight(1f), onClick = { Sender.stopShare() }) { Text("Stop sharing") }
        }
    } else {
        Button(modifier = Modifier.fillMaxWidth(), enabled = Sender.items.isNotEmpty(), onClick = { Sender.startShare() }) { Text("Start sharing") }
    }
    com.mochi.manager.ui.tools.Hint("Changing the file list needs sharing to be stopped and started again.")
    }
}

/** Shown on top of everything so a request is never missed when another tab is open. */
@Composable
fun SenderIncomingDialog() {
    val inc = Sender.incoming ?: return
    val total = inc.files.sumOf { maxOf(it.second, 0L) }
    AlertDialog(
        onDismissRequest = { inc.decision.complete(false) },
        title = { Text("Receive files?") },
        text = {
            Column {
                Text("${inc.from} wants to send ${inc.files.size} file${if (inc.files.size == 1) "" else "s"} (${Sender.fmt(total)}):")
                Spacer(Modifier.height(6.dp))
                inc.files.take(6).forEach { Text(it.first, fontSize = 13.sp) }
                if (inc.files.size > 6) Text("... and ${inc.files.size - 6} more", fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = { inc.decision.complete(true) }) { Text("Accept") } },
        dismissButton = { TextButton(onClick = { inc.decision.complete(false) }) { Text("Decline") } },
    )
}
