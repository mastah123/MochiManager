package com.mochi.manager.ui.tools

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

private class AppRow(
    val pkg: String, val label: String, val size: Long, val installed: Long, val system: Boolean,
    val version: String, val sourceDir: String, val splits: List<String>, val target: Int,
)

@Suppress("DEPRECATION")
private fun loadApps(ctx: Context): List<AppRow> {
    val pm = ctx.packageManager
    return pm.getInstalledApplications(0).map { ai ->
        val pi = try { pm.getPackageInfo(ai.packageName, 0) } catch (_: Exception) { null }
        val splits = ai.splitSourceDirs?.toList().orEmpty()
        AppRow(
            ai.packageName, ai.loadLabel(pm).toString(),
            File(ai.sourceDir).length() + splits.sumOf { File(it).length() },
            pi?.firstInstallTime ?: 0L, (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            pi?.versionName ?: "", ai.sourceDir, splits, ai.targetSdkVersion,
        )
    }
}

/** Copies the app's installer file(s) to Download/MochiManager/APK. Returns the place it went, or null. */
private fun backupApp(ctx: Context, a: AppRow): File? {
    return try {
        val dir = ImgTools.outDir(Environment.DIRECTORY_DOWNLOADS, "MochiManager/APK")
        val base = (a.label + "_" + a.version).replace(Regex("[^A-Za-z0-9 ._-]"), "_")
        if (a.splits.isEmpty()) {
            val dest = ImgTools.uniqueFile(dir, base, "apk")
            File(a.sourceDir).copyTo(dest, overwrite = true)
            ImgTools.scan(ctx, dest, "application/vnd.android.package-archive")
            dest
        } else {
            var d = File(dir, base)
            var n = 1
            while (d.exists()) { d = File(dir, "$base ($n)"); n++ }
            d.mkdirs()
            (listOf(a.sourceDir) + a.splits).forEach { File(it).copyTo(File(d, File(it).name), overwrite = true) }
            d
        }
    } catch (_: Throwable) {
        null
    }
}

/** Lists installed apps; back up their APKs, open them, see their info or uninstall. */
@Composable
fun AppManagerScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf<List<AppRow>?>(null) }
    var which by remember { mutableStateOf(0) }
    var sort by remember { mutableStateOf(0) }
    var q by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var open by remember { mutableStateOf<AppRow?>(null) }
    val ticked = remember { mutableStateListOf<String>() }
    val dateFmt = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }

    LaunchedEffect(reload) {
        apps = null
        apps = withContext(Dispatchers.IO) { try { loadApps(ctx) } catch (_: Throwable) { emptyList() } }
    }
    val list = (apps ?: emptyList())
        .filter { (which == 2 || (which == 1) == it.system) && (q.isBlank() || it.label.contains(q, true) || it.pkg.contains(q, true)) }
        .let { l ->
            when (sort) {
                0 -> l.sortedBy { it.label.lowercase() }
                1 -> l.sortedByDescending { it.size }
                else -> l.sortedByDescending { it.installed }
            }
        }

    fun backup(sel: List<AppRow>) {
        busy = true
        status = "Backing up ..."
        ImgTools.scope.launch {
            var ok = 0
            sel.forEach { if (backupApp(ctx, it) != null) ok++ }
            status = "Backed up $ok of ${sel.size} in Download/MochiManager/APK"
            busy = false
            ImgTools.toast(ctx, status)
        }
    }

    val a = open
    if (a != null) AlertDialog(
        onDismissRequest = { open = null },
        title = { Text(a.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(a.pkg, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                Text("Version ${a.version.ifEmpty { "unknown" }}", fontSize = 13.sp)
                Text("Size ${ImgTools.fmt(a.size)}${if (a.splits.isNotEmpty()) " (${a.splits.size + 1} files)" else ""}", fontSize = 13.sp)
                Text("Installed ${if (a.installed > 0) dateFmt.format(Date(a.installed)) else "unknown"}", fontSize = 13.sp)
                Text("Built for Android API ${a.target}", fontSize = 13.sp)
                Spacer(Modifier.size(8.dp))
                val launch = ctx.packageManager.getLaunchIntentForPackage(a.pkg)
                TextButton(enabled = launch != null, onClick = { open = null; launch?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }) { Text("Open") }
                TextButton(onClick = { open = null; backup(listOf(a)) }) { Text("Back up APK") }
                TextButton(onClick = {
                    open = null
                    try {
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.pkg}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) { ImgTools.toast(ctx, "Can't open app info") }
                }) { Text("App info") }
                TextButton(enabled = !a.system, onClick = {
                    open = null
                    try {
                        ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${a.pkg}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) { ImgTools.toast(ctx, "Can't uninstall this app") }
                }) { Text(if (a.system) "Uninstall (system app)" else "Uninstall", color = if (a.system) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = { open = null }) { Text("Close") } },
    )

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipRow(listOf(0, 1, 2), which, { listOf("Installed", "System", "All")[it] }) { which = it }
            ChipRow(listOf(0, 1, 2), sort, { listOf("Name", "Biggest", "Newest")[it] }) { sort = it }
            OutlinedTextField(q, { q = it }, label = { Text("Search apps") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (apps == null) "Loading ..." else "${list.size} apps", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.weight(1f))
                TextButton(onClick = { reload++ }) { Text("Refresh") }
                if (ticked.isNotEmpty()) Button(enabled = !busy, onClick = {
                    val sel = (apps ?: emptyList()).filter { it.pkg in ticked }
                    backup(sel); ticked.clear()
                }) { Text("Back up ${ticked.size}") }
            }
            if (status.isNotEmpty()) Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.pkg }) { app ->
                val icon = remember(app.pkg) {
                    try { ctx.packageManager.getApplicationIcon(app.pkg).toBitmap(96, 96).asImageBitmap() } catch (_: Throwable) { null }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)
                        .clickable { open = app }.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(app.pkg in ticked, { if (it) ticked.add(app.pkg) else ticked.remove(app.pkg) })
                    if (icon != null) Image(icon, null, Modifier.size(40.dp))
                    else Spacer(Modifier.size(40.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(app.label, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                        Text("${app.version.ifEmpty { "-" }}  ·  ${ImgTools.fmt(app.size)}", fontSize = 12.sp, maxLines = 1, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}
