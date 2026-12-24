package com.mochi.manager.ui.net

import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.NetworkWifi
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.NetTools

/** Runs one tool at a time on a background thread and collects its output lines. */
class ToolRun {
    val lines = mutableStateListOf<String>()
    var running by mutableStateOf(false)
        private set
    @Volatile private var gen = 0
    private val main = Handler(Looper.getMainLooper())

    fun start(block: (emit: (String) -> Unit, active: () -> Boolean) -> Unit) {
        val mine = ++gen
        lines.clear()
        running = true
        Thread {
            try {
                block({ s -> main.post { if (gen == mine) lines.add(s) } }, { gen == mine })
            } catch (e: Exception) {
                main.post { if (gen == mine) lines.add("Error: ${e.message}") }
            } finally {
                main.post { if (gen == mine) running = false }
            }
        }.start()
    }

    fun stop() {
        gen++
        running = false
    }
}

private class ToolDef(val id: String, val name: String, val about: String, val icon: ImageVector)

private val tools = listOf(
    ToolDef("trace", "Traceroute", "See the hops on the way to a host", Icons.Filled.Timeline),
    ToolDef("port", "Port scanner", "Find open ports on a device you own", Icons.Filled.Search),
    ToolDef("dns", "DNS lookup", "Name to address, and address to name", Icons.Filled.Dns),
    ToolDef("web", "Website checker", "Status, speed, headers and certificate", Icons.Filled.Language),
    ToolDef("lan", "LAN scanner", "List the devices on your Wi-Fi", Icons.Filled.Wifi),
    ToolDef("bonjour", "Bonjour / UPnP", "Find printers, TVs and speakers", Icons.Filled.Cast),
    ToolDef("wifi", "Wi-Fi scanner", "Nearby networks, signal and channel", Icons.Filled.NetworkWifi),
    ToolDef("watch", "Watcher", "Get a notification when a host goes down", Icons.Filled.Visibility),
    ToolDef("subnet", "Subnet calculator", "Netmask, range and host count", Icons.Filled.DeviceHub),
    ToolDef("tcp", "TCP / Telnet client", "Open a raw connection and type to it", Icons.Filled.Keyboard),
    ToolDef("wol", "Wake-on-LAN", "Turn on a PC from this phone", Icons.Filled.PowerSettingsNew),
)

@Composable
fun NetToolsScreen(active: Boolean, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = active && open != null) { open = null }
    val def = tools.firstOrNull { it.id == open }
    if (def == null) {
        LazyColumn(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(tools) { _, t ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)
                        .clickable { open = t.id }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(t.icon, null, tint = com.mochi.manager.ui.theme.LocalMochi.current.accent)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(t.name, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(t.about, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
        return
    }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding().padding(16.dp)) {
        Text(def.name, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(12.dp))
        when (def.id) {
            "trace" -> HostTool("Host or IP", "google.com", "Trace") { h, run -> run.start { e, a -> NetTools.traceroute(h, a, e) } }
            "dns" -> HostTool("Name or IP", "google.com", "Look up") { h, run -> run.start { e, _ -> NetTools.dns(h, e) } }
            "web" -> HostTool("Web address", "example.com", "Check") { h, run -> run.start { e, _ -> NetTools.website(h, e) } }
            "port" -> PortTool()
            "lan" -> LanTool()
            "bonjour" -> BonjourTool()
            "wifi" -> WifiTool()
            "watch" -> WatchTool()
            "subnet" -> SubnetTool()
            "tcp" -> TcpTool()
            "wol" -> WolTool()
        }
    }
}

@Composable
fun Output(lines: List<String>, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)
            .verticalScroll(scroll).padding(14.dp),
    ) {
        if (lines.isEmpty()) Text("Nothing yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        lines.forEach { Text(it, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) }
    }
}

@Composable
fun RunButton(label: String, run: ToolRun, enabled: Boolean = true, onGo: () -> Unit) {
    if (run.running) {
        OutlinedButton(onClick = { run.stop() }, modifier = Modifier.fillMaxWidth()) { Text("Stop") }
    } else {
        Button(onClick = onGo, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(label) }
    }
}

@Composable
private fun ColumnScope.HostTool(hint: String, placeholder: String, button: String, go: (String, ToolRun) -> Unit) {
    val run = remember { ToolRun() }
    var host by remember { mutableStateOf("") }
    OutlinedTextField(
        host, { host = it.trim() }, label = { Text(hint) }, placeholder = { Text(placeholder) },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    RunButton(button, run, host.isNotEmpty()) { go(host, run) }
    Spacer(Modifier.height(8.dp))
    Output(run.lines, Modifier.weight(1f))
}

@Composable
private fun ColumnScope.PortTool() {
    val run = remember { ToolRun() }
    var host by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(0) }
    var from by remember { mutableStateOf("1") }
    var to by remember { mutableStateOf("1024") }
    OutlinedTextField(host, { host = it.trim() }, label = { Text("Host or IP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { mode = 0 }, enabled = mode != 0) { Text("Common ports") }
        OutlinedButton(onClick = { mode = 1 }, enabled = mode != 1) { Text("Range") }
    }
    if (mode == 1) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(from, { from = it.filter(Char::isDigit).take(5) }, label = { Text("From") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(to, { to = it.filter(Char::isDigit).take(5) }, label = { Text("To") }, singleLine = true, modifier = Modifier.weight(1f))
        }
    }
    Text("Only scan devices you own or have permission to test.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp))
    RunButton("Scan", run, host.isNotEmpty()) {
        val ports = if (mode == 0) NetTools.commonPorts else {
            val a = (from.toIntOrNull() ?: 1).coerceIn(1, 65535)
            val b = (to.toIntOrNull() ?: a).coerceIn(a, 65535)
            (a..b).toList()
        }
        run.start { e, a -> NetTools.portScan(host, ports, a, e) }
    }
    Spacer(Modifier.height(8.dp))
    Output(run.lines, Modifier.weight(1f))
}
