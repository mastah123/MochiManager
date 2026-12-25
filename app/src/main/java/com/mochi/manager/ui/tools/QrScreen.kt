package com.mochi.manager.ui.tools

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.ImgFormat
import com.mochi.manager.data.ImgTools
import com.mochi.manager.data.QrTools
import kotlinx.coroutines.launch

/** Make a QR code from text or Wi-Fi details, or read one from a picture. */
@Composable
fun QrScreen(modifier: Modifier = Modifier) {
    var mode by remember { mutableStateOf(0) }
    ToolPage(modifier) {
        ChipRow(listOf(0, 1), mode, { if (it == 0) "Make" else "Read from picture" }) { mode = it }
        if (mode == 0) QrMake() else QrRead()
    }
}

@Composable
private fun QrMake() {
    val ctx = LocalContext.current
    var kind by remember { mutableStateOf(0) }
    var text by remember { mutableStateOf("") }
    var ssid by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var sec by remember { mutableStateOf("WPA") }
    val payload = if (kind == 0) text else if (ssid.isBlank()) "" else "WIFI:T:$sec;S:${QrTools.esc(ssid)};P:${QrTools.esc(pass)};;"
    val bmp = remember(payload) { if (payload.isBlank()) null else try { QrTools.make(payload) } catch (_: Throwable) { null } }

    ToolCard("What should it hold?") {
        ChipRow(listOf(0, 1), kind, { if (it == 0) "Text or link" else "Wi-Fi" }) { kind = it }
        if (kind == 0) {
            OutlinedTextField(text, { text = it }, label = { Text("Text or link") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        } else {
            OutlinedTextField(ssid, { ssid = it }, label = { Text("Network name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pass, { pass = it }, label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = sec != "nopass")
            ChipRow(listOf("WPA", "WEP", "nopass"), sec, { if (it == "nopass") "Open" else it }) { sec = it }
        }
    }
    if (payload.isNotBlank()) ToolCard("Your QR code") {
        if (bmp == null) {
            Hint("That is too long for a QR code.")
        } else {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(bmp.asImageBitmap(), null, Modifier.size(260.dp).clip(RoundedCornerShape(12.dp)).background(Color.White))
            }
            Button(modifier = Modifier.fillMaxWidth(), onClick = {
                ImgTools.scope.launch {
                    try {
                        val big = QrTools.make(payload, 1024)
                        val f = ImgTools.save(ctx, big, ImgFormat.PNG, 100, ImgTools.outDir(sub = "MochiManager/QR"), "QR")
                        ImgTools.scan(ctx, f, "image/png")
                        big.recycle()
                        ImgTools.toast(ctx, "Saved in Pictures/MochiManager/QR")
                    } catch (_: Throwable) {
                        ImgTools.toast(ctx, "Couldn't save it")
                    }
                }
            }) { Text("Save as picture") }
        }
    }
}

@Composable
private fun QrRead() {
    val ctx = LocalContext.current
    var shown by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var name by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf(false) }
    if (picking) PathPicker("Choose a picture", pickFolders = false, pickFiles = true, multi = false, extensions = IMAGE_EXT, onDismiss = { picking = false }) { list ->
        picking = false
        val u: Uri? = Uri.fromFile(java.io.File(list.first()))
        if (u != null) {
            name = ImgTools.nameOf(ctx, u)
            shown = null
            status = "Reading ..."
            ImgTools.scope.launch {
                val txt = try {
                    val b = ImgTools.decode(ctx, u, 1f, 1800)
                    val r = QrTools.read(b)
                    b.recycle()
                    r
                } catch (_: Throwable) {
                    null
                }
                shown = txt
                status = if (txt == null) "No QR code found in this picture." else ""
            }
        }
    }
    PickRow("Picture with a QR code", name, Icons.Filled.Image) { picking = true }
    if (status.isNotEmpty()) Hint(status)
    val r = shown
    if (r != null) ToolCard("It says") {
        SelectionContainer { Text(r, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(modifier = Modifier.weight(1f), onClick = { copyPlain(ctx, r) }) { Text("Copy") }
            if (r.startsWith("http://") || r.startsWith("https://")) OutlinedButton(modifier = Modifier.weight(1f), onClick = {
                try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (_: Exception) { ImgTools.toast(ctx, "No app can open this link") }
            }) { Text("Open link") }
        }
        if (r.startsWith("WIFI:")) Hint("This is a Wi-Fi code: S is the network name, P the password.")
    }
}
