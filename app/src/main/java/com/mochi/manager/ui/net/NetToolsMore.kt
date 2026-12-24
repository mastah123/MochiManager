package com.mochi.manager.ui.net

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.NetTools
import java.net.InetSocketAddress
import java.net.Socket

@Composable
fun SubnetTool() {
    var input by remember { mutableStateOf("192.168.1.10/24") }
    val rows = NetTools.subnet(input)
    OutlinedTextField(
        input, { input = it }, label = { Text("Address and prefix") },
        placeholder = { Text("192.168.1.10/24 or 10.0.0.1 255.255.0.0") },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    if (rows == null) {
        Text("Not a valid address.", color = MaterialTheme.colorScheme.error)
    } else {
        com.mochi.manager.ui.tools.ToolCard {
        rows.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = MaterialTheme.colorScheme.outline)
                Text(v, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        }
    }
}

@Composable
fun ColumnScope.TcpTool() {
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("23") }
    var msg by remember { mutableStateOf("") }
    val sock = remember { arrayOfNulls<Socket>(1) }
    var connected by remember { mutableStateOf(false) }
    val lines = remember { mutableStateListOf<String>() }
    val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }

    DisposableEffect(Unit) {
        onDispose { try { sock[0]?.close() } catch (_: Exception) { } }
    }

    fun disconnect() {
        try { sock[0]?.close() } catch (_: Exception) { }
        sock[0] = null
        connected = false
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(host, { host = it.trim() }, label = { Text("Host") }, singleLine = true, enabled = !connected, modifier = Modifier.weight(2f))
        OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text("Port") }, singleLine = true, enabled = !connected, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    if (!connected) {
        Button(enabled = host.isNotEmpty() && (port.toIntOrNull() ?: 0) in 1..65535, onClick = {
            val h = host
            val p = port.toInt()
            lines.clear()
            lines.add("Connecting to $h:$p ...")
            Thread {
                try {
                    val s = Socket()
                    s.connect(InetSocketAddress(h, p), 8000)
                    sock[0] = s
                    main.post { connected = true; lines.add("Connected") }
                    val ins = s.getInputStream()
                    val buf = ByteArray(2048)
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        // Drop Telnet negotiation (IAC ...) so only readable text shows.
                        val out = StringBuilder()
                        var i = 0
                        while (i < n) {
                            val b = buf[i].toInt() and 255
                            if (b == 255) {
                                i += if (i + 1 < n && (buf[i + 1].toInt() and 255) in 251..254) 3 else 2
                                continue
                            }
                            out.append(b.toChar())
                            i++
                        }
                        val text = out.toString().replace("\r", "")
                        if (text.isNotEmpty()) main.post { text.split("\n").filter { it.isNotEmpty() }.forEach { lines.add(it) } }
                    }
                    main.post { lines.add("Closed by the other side"); connected = false }
                } catch (e: Exception) {
                    main.post { if (sock[0] != null || !connected) lines.add("Stopped: ${e.message ?: "failed"}"); connected = false }
                }
            }.start()
        }) { Text("Connect") }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(msg, { msg = it }, label = { Text("Send") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = {
                val s = sock[0]
                val m = msg
                if (s != null) Thread {
                    try {
                        s.getOutputStream().apply { write((m + "\r\n").toByteArray()); flush() }
                        main.post { lines.add("> $m") }
                    } catch (e: Exception) {
                        main.post { lines.add("Send failed: ${e.message}") }
                    }
                }.start()
                msg = ""
            }) { Text("Send") }
        }
        OutlinedButton(onClick = { disconnect() }) { Text("Disconnect") }
    }
    Spacer(Modifier.height(8.dp))
    Output(lines, Modifier.weight(1f))
}

private fun loadDevices(c: Context): List<Pair<String, String>> =
    c.getSharedPreferences("wol", Context.MODE_PRIVATE).getStringSet("devices", emptySet())!!
        .mapNotNull { val i = it.indexOf('|'); if (i > 0) it.substring(0, i) to it.substring(i + 1) else null }
        .sortedBy { it.first.lowercase() }

private fun saveDevices(c: Context, list: List<Pair<String, String>>) {
    c.getSharedPreferences("wol", Context.MODE_PRIVATE).edit()
        .putStringSet("devices", list.map { "${it.first.replace("|", " ")}|${it.second}" }.toSet()).apply()
}

@Composable
fun WolTool() {
    val ctx = LocalContext.current
    val devices = remember { mutableStateListOf<Pair<String, String>>().apply { addAll(loadDevices(ctx)) } }
    var name by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    fun send(m: String) {
        val bytes = NetTools.parseMac(m)
        if (bytes == null) {
            Toast.makeText(ctx, "That isn't a valid MAC address", Toast.LENGTH_SHORT).show()
            return
        }
        Thread {
            val ok = try { NetTools.wake(bytes); true } catch (_: Exception) { false }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                Toast.makeText(ctx, if (ok) "Wake signal sent" else "Couldn't send. Is Wi-Fi on?", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }
    OutlinedTextField(mac, { mac = it.trim() }, label = { Text("MAC address") }, placeholder = { Text("AA:BB:CC:DD:EE:FF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(name, { name = it }, label = { Text("Name (to save it)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { send(mac) }, enabled = mac.isNotEmpty()) { Text("Wake") }
        OutlinedButton(enabled = mac.isNotEmpty() && name.isNotBlank(), onClick = {
            if (NetTools.parseMac(mac) == null) {
                Toast.makeText(ctx, "That isn't a valid MAC address", Toast.LENGTH_SHORT).show()
            } else {
                devices.removeAll { it.second.equals(mac, true) }
                devices.add(name.trim() to mac.uppercase().replace("-", ":"))
                saveDevices(ctx, devices)
                name = ""
            }
        }) { Text("Save") }
    }
    Spacer(Modifier.height(10.dp))
    Text("Saved devices", style = MaterialTheme.typography.titleSmall)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (devices.isEmpty()) Text("None yet.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        devices.toList().forEach { d ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(d.first)
                    Text(d.second, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { send(d.second) }) { Text("Wake") }
                OutlinedButton(onClick = { devices.remove(d); saveDevices(ctx, devices) }) { Text("Delete") }
            }
        }
    }
    Text(
        "The PC must have Wake-on-LAN turned on and be on the same network.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
    )
}
