package com.mochi.manager.ui.net

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.BonjourScan
import com.mochi.manager.data.NetScan
import com.mochi.manager.data.Watcher

@Composable
fun ColumnScope.LanTool() {
    val run = remember { ToolRun() }
    Text("Finds devices on this Wi-Fi (the /24 range of your address).", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    RunButton("Scan network", run) { run.start { e, a -> NetScan.lanScan(a, e) } }
    Spacer(Modifier.height(8.dp))
    Output(run.lines, Modifier.weight(1f))
}

@Composable
fun ColumnScope.BonjourTool() {
    val ctx = LocalContext.current
    val run = remember { ToolRun() }
    Text("Lists printers, TVs, speakers and other devices that announce themselves (Bonjour and UPnP). Takes about 10 seconds.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    RunButton("Search", run) {
        run.start { e, a ->
            val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val lock = try { wm.createMulticastLock("mochi").also { it.setReferenceCounted(false); it.acquire() } } catch (_: Exception) { null }
            val b = BonjourScan(ctx, e)
            try {
                e("Searching ...")
                b.start()
                NetScan.ssdp(6, a, e)
                var t = 0
                while (t < 8 && a()) { Thread.sleep(500); t++ }
                if (a()) e("Done")
            } finally {
                b.stop()
                try { lock?.release() } catch (_: Exception) { }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Output(run.lines, Modifier.weight(1f))
}

private fun channel(freq: Int): Int = when {
    freq == 2484 -> 14
    freq in 2412..2472 -> (freq - 2407) / 5
    freq in 5000..5895 -> (freq - 5000) / 5
    freq >= 5955 -> (freq - 5950) / 5
    else -> 0
}

private fun security(cap: String): String = when {
    cap.contains("SAE") || cap.contains("WPA3") -> "WPA3"
    cap.contains("WPA2") || cap.contains("RSN") -> "WPA2"
    cap.contains("WPA") -> "WPA"
    cap.contains("WEP") -> "WEP"
    else -> "Open"
}

@Composable
fun ColumnScope.WifiTool() {
    val ctx = LocalContext.current
    val wm = remember { ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
    var granted by remember { mutableStateOf(ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) }
    val results = remember { mutableStateListOf<ScanResult>() }
    var note by remember { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    fun refresh() {
        try {
            val list = wm.scanResults.sortedByDescending { it.level }
            results.clear()
            results.addAll(list)
        } catch (_: SecurityException) {
            note = "Permission is missing."
        }
    }

    DisposableEffect(granted) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { if (granted) refresh() }
        }
        ctx.registerReceiver(r, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION))
        if (granted) refresh()
        onDispose { try { ctx.unregisterReceiver(r) } catch (_: Exception) { } }
    }

    if (!granted) {
        Text("Android only shows nearby Wi-Fi networks to apps that have the Location permission. MochiManager doesn't use your location.", fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Button(onClick = { launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) { Text("Allow location") }
        return
    }
    Button(onClick = {
        val lm = ctx.getSystemService(LocationManager::class.java)
        @Suppress("DEPRECATION")
        val ok = try { wm.startScan() } catch (_: Exception) { false }
        note = when {
            !wm.isWifiEnabled -> "Wi-Fi is off."
            lm != null && !lm.isLocationEnabled -> "Turn on Location in the phone's quick settings, or no networks are shown."
            !ok -> "Android limits how often scanning is allowed. Showing the latest results."
            else -> "Scanning ..."
        }
        refresh()
    }) { Text("Scan") }
    if (note.isNotEmpty()) Text(note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(8.dp))
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (results.isEmpty()) Text("No networks yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        results.forEach { r ->
            @Suppress("DEPRECATION")
            val name = r.SSID.ifEmpty { "(hidden)" }
            Column {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${r.level} dBm   ch ${channel(r.frequency)}   ${if (r.frequency > 4900) "5/6 GHz" else "2.4 GHz"}   ${security(r.capabilities)}",
                    fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                )
                Text(r.BSSID, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ColumnScope.WatchTool() {
    val ctx = LocalContext.current
    remember { Watcher.load(ctx) }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(host, { host = it.trim() }, label = { Text("Host or IP") }, singleLine = true, modifier = Modifier.weight(2f))
        OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text("Port") }, placeholder = { Text("ping") }, singleLine = true, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(enabled = host.isNotEmpty(), onClick = {
            Watcher.add(ctx, host, port.toIntOrNull()?.takeIf { it in 1..65535 })
            host = ""; port = ""
        }) { Text("Add") }
        if (Watcher.running) OutlinedButton(onClick = { Watcher.stop() }) { Text("Stop watching") }
        else Button(enabled = Watcher.entries.isNotEmpty(), onClick = { Watcher.start(ctx) }) { Text("Start watching") }
    }
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("Check every", fontSize = 13.sp)
        listOf(30 to "30 s", 60 to "1 min", 300 to "5 min").forEach { (s, label) ->
            OutlinedButton(enabled = Watcher.intervalSec != s, onClick = { Watcher.setInterval(ctx, s) }) { Text(label) }
        }
    }
    Spacer(Modifier.height(8.dp))
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (Watcher.entries.isEmpty()) Text("Nothing to watch yet. Leave the port empty to ping, or type a port to check that service.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Watcher.entries.toList().forEach { e ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    "\u25CF",
                    color = when (e.up) { true -> Color(0xFF3DAA5C); false -> Color(0xFFD9534F); null -> Color.Gray },
                    fontSize = 18.sp,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.label)
                    Text(
                        when (e.up) { true -> "Up  ${e.ms} ms"; false -> "Down"; null -> "Not checked yet" },
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = { Watcher.remove(ctx, e) }) { Text("Remove") }
            }
        }
    }
    Text(
        "Works while MochiManager is running. Android may stop it after a long time in the background.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
    )
}
