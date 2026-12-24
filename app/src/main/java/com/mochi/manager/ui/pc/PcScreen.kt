package com.mochi.manager.ui.pc

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.PcService
import com.mochi.manager.data.PcServer
import com.mochi.manager.ui.theme.LocalMochi

/** Start and stop View on PC and show the address and PIN to type on the computer. */
@Composable
fun PcScreen(roots: List<String>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val accent = LocalMochi.current.accent
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("View on PC", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "Open your phone's files from a computer on the same Wi-Fi. Browse, download, upload, rename and delete.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.outline,
        )
        if (PcServer.running) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LocalMochi.current.card)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Type this in the computer's browser", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                SelectionContainer { Text(PcServer.address, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = accent) }
                val port = PcServer.address.substringAfterLast(':')
                val others = PcServer.allIps().map { it.second }.filter { !PcServer.address.contains(it) }
                if (others.isNotEmpty()) {
                    Text("Not loading? Try " + others.joinToString(" or ") { "http://$it:$port" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                }
                Text("Then enter this PIN", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 8.dp))
                Text(PcServer.pin, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, letterSpacing = 8.sp)
            }
            Button(onClick = { PcService.stop(context) }) { Text("Stop") }
        } else {
            PcServer.error?.let { Text(it, fontSize = 15.sp, color = MaterialTheme.colorScheme.error) }
            Button(onClick = {
                if (context is Activity && Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    context.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 8)
                }
                PcService.start(context, roots)
            }) { Text("Start") }
        }
        Text(
            "Anyone with the address and PIN on your Wi-Fi can change your files while this is on. Stop it when you are done.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}
