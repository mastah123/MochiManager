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
    Column(
        modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Send", "Receive", "Share link").forEachIndexed { i, label ->
                if (i == mode) Button(onClick = { Sender.mode = i }) { Text(label) }
                else OutlinedButton(onClick = { Sender.mode = i }) { Text(label) }
            }
        }
        if (mode != 1) {
            Text("Files (${Sender.items.size})", style = MaterialTheme.typography.titleSmall)
            if (Sender.items.isEmpty()) Text("None yet. Add files here, or select files in a folder and choose More > Send.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Sender.items.toList().take(30).forEach { Text("${it.name}   ${Sender.fmt(it.size)}", fontSize = 13.sp) }
            if (Sender.items.size > 30) Text("... and ${Sender.items.size - 30} more", fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Add files") }
                OutlinedButton(onClick = { Sender.items.clear() }, enabled = Sender.items.isNotEmpty() && !Sender.sending && !Sender.sharing) { Text("Clear") }
            }
        }
        when (mode) {
            0 -> SendPart()
            1 -> ReceivePart()
            else -> SharePart()
        }
        if (Sender.status.isNotEmpty()) Text(Sender.status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SendPart() {
    var ip by remember { mutableStateOf("") }
    Text("Nearby phones", style = MaterialTheme.typography.titleSmall)
    Text("The other phone needs MochiManager open on its Receive tab, on the same Wi-Fi.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (Sender.nearby.isEmpty()) Text("Looking ...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Sender.nearby.toList().forEach { p ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.name)
                Text(p.ip, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(enabled = Sender.items.isNotEmpty() && !Sender.sending, onClick = { Sender.send(p.ip, p.port) }) { Text("Send") }
        }
    }
    Text("Or type its address", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(ip, { ip = it.trim() }, label = { Text("IP address") }, placeholder = { Text("192.168.1.20") }, singleLine = true, modifier = Modifier.weight(1f))
        Button(enabled = ip.isNotEmpty() && Sender.items.isNotEmpty() && !Sender.sending, onClick = { Sender.send(ip, Sender.PORT) }) { Text("Send") }
    }
    if (Sender.sending) OutlinedButton(onClick = { Sender.cancelSend() }) { Text("Cancel sending") }
}

@Composable
private fun ReceivePart() {
    val ctx = LocalContext.current
    Text("Turn this on and the other phone can send you files. You always get an Accept or Decline first.", fontSize = 13.sp)
    if (Sender.receiving) {
        Text("This phone is visible as \"MochiManager ${android.os.Build.MODEL}\"", fontSize = 13.sp)
        Text("Address: ${PcServer.localIp() ?: "no Wi-Fi"}", fontSize = 13.sp)
        OutlinedButton(onClick = { Sender.stopReceive() }) { Text("Stop receiving") }
    } else {
        Button(onClick = { Sender.startReceive(ctx) }) { Text("Start receiving") }
    }
    Text("Saved in Download/MochiReceived. Keep MochiManager open while files arrive.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SharePart() {
    val ctx = LocalContext.current
    Text("Anyone on your Wi-Fi who opens the link can download these files. No app needed on their side.", fontSize = 13.sp)
    if (Sender.sharing) {
        Text(Sender.shareUrl, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("link", Sender.shareUrl))
                Toast.makeText(ctx, "Link copied", Toast.LENGTH_SHORT).show()
            }) { Text("Copy link") }
            OutlinedButton(onClick = { Sender.stopShare() }) { Text("Stop sharing") }
        }
    } else {
        Button(enabled = Sender.items.isNotEmpty(), onClick = { Sender.startShare() }) { Text("Start sharing") }
    }
    Spacer(Modifier.height(2.dp))
    Text("Changing the file list needs sharing to be stopped and started again.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
