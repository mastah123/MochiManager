package com.mochi.manager.ui.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.Inet4Address

private class NetInfo(
    val type: String,
    val ssid: String?,
    val ips: List<String>,
    val gateway: String?,
    val dns: List<String>,
    val speed: Int?,
    val signal: String?,
)

private fun readNetInfo(context: Context): NetInfo {
    val cm: ConnectivityManager? = context.getSystemService(ConnectivityManager::class.java)
    val net = cm?.activeNetwork
    val caps = net?.let { cm?.getNetworkCapabilities(it) }
    val lp = net?.let { cm?.getLinkProperties(it) }
    val type = when {
        caps == null -> "Not connected"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        else -> "Other"
    }
    val ips = lp?.linkAddresses?.map { it.address }?.filterIsInstance<Inet4Address>()?.mapNotNull { it.hostAddress }.orEmpty()
    val gateway = lp?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress
    val dns = lp?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()
    var ssid: String? = null
    var speed: Int? = null
    var signal: String? = null
    if (type == "Wi-Fi") {
        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val wi = wm.connectionInfo
            if (wi != null) {
                ssid = wi.ssid?.trim('"')?.takeIf { it.isNotEmpty() && it != "<unknown ssid>" }
                speed = wi.linkSpeed.takeIf { it > 0 }
                val rssi = wi.rssi
                if (rssi > -127) {
                    val word = when {
                        rssi >= -55 -> "excellent"
                        rssi >= -67 -> "good"
                        rssi >= -80 -> "fair"
                        else -> "weak"
                    }
                    signal = "$rssi dBm ($word)"
                }
            }
        } catch (_: Exception) {
        }
    }
    return NetInfo(type, ssid, ips, gateway, dns, speed, signal)
}

/** What the phone's connection looks like, plus a ping tool. */
@Composable
fun NetInfoScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val info = remember(tick) { readNetInfo(context) }
    var host by remember { mutableStateOf("") }
    val lines = remember { mutableStateListOf<String>() }
    var pinging by remember { mutableStateOf(false) }
    val procRef = remember { arrayOfNulls<Process>(1) }
    val scope = rememberCoroutineScope()
    DisposableEffect(Unit) { onDispose { procRef[0]?.destroy() } }

    fun startPing() {
        val h = host.trim()
        lines.clear()
        if (!Regex("[A-Za-z0-9][A-Za-z0-9.:_-]{0,252}").matches(h)) {
            lines.add("Enter a valid host name or IP address.")
            return
        }
        pinging = true
        scope.launch(Dispatchers.IO) {
            try {
                val p = ProcessBuilder("/system/bin/ping", "-c", "4", "-W", "3", h).redirectErrorStream(true).start()
                procRef[0] = p
                p.inputStream.bufferedReader().forEachLine { l -> if (l.isNotBlank()) lines.add(l) }
                p.waitFor()
            } catch (e: Exception) {
                lines.add("Ping isn't available on this phone.")
            } finally {
                procRef[0] = null
                pinging = false
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Connection", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                TextButton(onClick = { tick++ }) { Text("Refresh") }
            }
            InfoRow("Type", info.type)
            info.ssid?.let { InfoRow("Wi-Fi name", it) }
            InfoRow("Phone IP", info.ips.joinToString().ifEmpty { "-" })
            InfoRow("Gateway", info.gateway ?: "-")
            InfoRow("DNS", info.dns.joinToString().ifEmpty { "-" })
            info.speed?.let { InfoRow("Link speed", "$it Mbps") }
            info.signal?.let { InfoRow("Signal", it) }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Ping", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("Host name or IP") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                info.gateway?.let { gw -> OutlinedButton(onClick = { host = gw }) { Text("Gateway") } }
                OutlinedButton(onClick = { host = "8.8.8.8" }) { Text("8.8.8.8") }
            }
            Button(onClick = { if (pinging) procRef[0]?.destroy() else startPing() }) {
                Text(if (pinging) "Stop" else "Ping")
            }
            lines.forEach {
                Text(it, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row {
        Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.weight(0.4f))
        Text(value, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(0.6f))
    }
}
